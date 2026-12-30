package com.liskovsoft.smartyoutubetv2.common.misc;

import android.app.ActivityManager;
import android.app.Application;
import android.content.Context;
import android.content.Intent;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs;
import com.liskovsoft.smartyoutubetv2.common.prefs.RemoteControlData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.util.Collections;
import java.util.Scanner;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class DialDiscoveryTest {
    @Before
    public void resetPreferences() {
        ReflectionHelpers.setStaticField(AppPrefs.class, "sInstance", null);
        ReflectionHelpers.setStaticField(RemoteControlData.class, "sInstance", null);
    }

    @Test
    public void changingDiscoveryWhileCodePairingIsActiveUpdatesTheService() {
        Application app = RuntimeEnvironment.getApplication();
        GlobalPreferences.instance(app);
        RemoteControlData data = RemoteControlData.instance(app);
        assertTrue(data.isDialEnabled());
        data.enableDeviceLink(true);
        Utils.updateRemoteControlService(app);
        ActivityManager.RunningServiceInfo running = new ActivityManager.RunningServiceInfo();
        running.service = shadowOf(app).getNextStartedService().getComponent();
        shadowOf((ActivityManager) app.getSystemService(Context.ACTIVITY_SERVICE))
                .setServices(Collections.singletonList(running));

        data.enableDial(false);
        Utils.updateRemoteControlService(app);
        assertTrue(data.isRemoteListeningEnabled());
        Intent refresh = shadowOf(app).getNextStartedService();
        assertEquals(RemoteControlService.class.getName(), refresh.getComponent().getClassName());

        data.enableDial(true);
        Utils.updateRemoteControlService(app);
        assertEquals(running.service, shadowOf(app).getNextStartedService().getComponent());

        data.enableDial(false);
        data.enableDeviceLink(false);
        Utils.updateRemoteControlService(app);
        assertNotNull(shadowOf(app).getNextStoppedService());
    }

    @Test
    public void existingTvCodePairingDoesNotOverrideSavedDiscoveryOptOut() {
        Application app = RuntimeEnvironment.getApplication();
        GlobalPreferences.instance(app);
        String saved = Helpers.mergeData(null, null, true, false, false, false, null, false, false, "saved-tv");
        AppPrefs.instance(app).setData("device_link_data", saved);
        RemoteControlData data = RemoteControlData.instance(app);
        assertTrue(data.isDeviceLinkEnabled());
        assertTrue(data.isRemoteListeningEnabled());
        assertFalse(data.isDialEnabled());
        assertEquals("saved-tv", data.getDialUdn());
    }

    @Test
    public void discoveryReturnsWorkingUrlsWhenPreferredPortIsBusy() throws Exception {
        Inet4Address ip = (Inet4Address) InetAddress.getByName("127.0.0.1");
        DialServer.LanAddress lan = new DialServer.LanAddress(NetworkInterface.getByInetAddress(ip), ip, (short) 8);
        try (ServerSocket busy = new ServerSocket(8765);
             DatagramSocket sender = new DatagramSocket(0, ip)) {
            DialServer.startStop(true, () -> new DialServer(RuntimeEnvironment.getApplication(),
                    "test-tv", "Family & TV", null, null, () -> Collections.singletonList(lan)));
            byte[] request = ("M-SEARCH * HTTP/1.1\r\nST: urn:dial-multiscreen-org:service:dial:1\r\n\r\n").getBytes("UTF-8");
            sender.setSoTimeout(200);
            DatagramPacket response = new DatagramPacket(new byte[2048], 2048);
            for (int i = 0; i < 25; i++) {
                sender.send(new DatagramPacket(request, request.length, ip, 1900));
                try {
                    sender.receive(response);
                    break;
                } catch (SocketTimeoutException retry) {
                    if (i == 24) {
                        fail("No DIAL response on loopback within 5 seconds");
                    }
                }
            }
            String reply = new String(response.getData(), 0, response.getLength(), "UTF-8");
            assertTrue(reply, reply.contains("USN: uuid:test-tv::"));
            String location = reply.split("LOCATION: ")[1].split("\r\n")[0];
            URL url = new URL(location);
            assertEquals(ip.getHostAddress(), url.getHost());
            assertNotEquals(busy.getLocalPort(), url.getPort());
            HttpURLConnection description = (HttpURLConnection) url.openConnection();
            description.setReadTimeout(2000);
            try (Scanner body = new Scanner(description.getInputStream(), "UTF-8")) {
                assertTrue(body.useDelimiter("\\A").next().contains("Family &amp; TV"));
            }
            String apps = description.getHeaderField("Application-URL");
            assertEquals(new URL(url, "/apps/").toString(), apps);
            HttpURLConnection status = (HttpURLConnection) new URL(apps + "YouTube").openConnection();
            status.setReadTimeout(2000);
            try (Scanner body = new Scanner(status.getInputStream(), "UTF-8")) {
                assertTrue(body.useDelimiter("\\A").next().contains("<name>YouTube</name>"));
            }
        } finally {
            DialServer.startStop(false, null);
        }
    }
}

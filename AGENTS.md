# Hướng dẫn làm việc với SmartTube Family

Tài liệu này áp dụng cho repo `huythedev/SmartTube`, nhánh chính `master`. Giữ hướng dẫn dự án ở đây. `CLAUDE.md` nhập lại tài liệu này bằng `@AGENTS.md` để tránh hai bản khác nhau.

## Đọc trước khi tiếp tục

1. Đọc [HANDOFF.md](HANDOFF.md) để biết trạng thái gần nhất, bằng chứng kiểm thử, vấn đề còn mở và thứ tự xử lý. Nếu người dùng giao việc mới, ưu tiên yêu cầu hiện tại. Không lặp lại các bước đã hoàn thành chỉ vì ghi chú cũ còn nhắc đến chúng.
2. So sánh nhánh và SHA trong ghi chú với mã đang mở. Chạy các lệnh chỉ đọc dưới đây. Nếu thư mục có thay đổi chưa commit, xác định phần của người dùng trước khi chỉnh sửa.
3. Đọc mục 3 để tìm nơi cần sửa, mục 4–5 cho giao diện và DIAL, mục 6 cho test, mục 7 cho CI và phiên bản. Với lỗi cụ thể, ghi nhận cách tái hiện và chạy bài kiểm thử gần lỗi nhất trước khi sửa.
4. Khi bàn giao, cập nhật [HANDOFF.md](HANDOFF.md) theo mục 8. Giữ hướng dẫn có giá trị lâu dài trong tệp này. Trạng thái tạm thời, SHA, đường dẫn artifact và việc còn mở thuộc về HANDOFF.md.

```sh
git status --short --branch
git log -3 --oneline --decorate
git diff --stat
git diff --cached --stat
git submodule status --recursive
```

## 1. Mục tiêu và phạm vi

SmartTube Family là bản chỉnh sửa SmartTube cho Android TV. Ưu tiên người xem ngồi xa màn hình và người chỉ dùng các phím mũi tên, OK, Back. Màn hình chính cần dễ tìm Trang chủ, Trẻ em, Ghép điện thoại và Cài đặt. Giữ cách điều khiển nhất quán giữa bản stable và beta.

- Trả lời người dùng bằng tiếng Việt khi họ dùng tiếng Việt. Dùng tên lớp, tên hàm và chú thích tiếng Anh theo mã nguồn hiện tại.
- Trước khi sửa, xem `git status -sb`, `git diff`, `git submodule status --recursive` và các hướng dẫn gần tệp cần sửa. Giữ nguyên phần việc đang dở của người khác.
- Tìm tất cả nơi gọi một hàm trước khi đổi hành vi. Kiểm tra cả Java, Kotlin, AndroidManifest, XML theo flavor và các test. Chọn thay đổi nhỏ nhất xử lý được nguyên nhân.
- Hạn chế thay đổi thư viện dùng chung nếu sửa ở ứng dụng đã đủ. Giữ kiểu xuống dòng của tệp hiện tại. Repo có cả LF và CRLF.
- Không đưa mã ghép nối, cookie YouTube, token, thông tin tài khoản, khóa ký hay mật khẩu vào mã nguồn, log, ảnh chụp hoặc artifact.
- Chỉ push, tạo tag hoặc phát hành khi người dùng yêu cầu hành động tương ứng. Push lên `master` chạy CI và, khi có khóa ký, tự xuất bản GitHub Release mới nhất cho trình cập nhật trong app.

## 2. Thiết lập môi trường

Dùng JDK 17, Gradle Wrapper 7.5, Android SDK Platform 34 và Build Tools 30.0.3. Không thay Gradle Wrapper để xử lý lỗi do máy đang chọn nhầm Java. Đặt `ANDROID_HOME` trỏ đến SDK hoặc khai báo `sdk.dir` trong `local.properties` trên máy.

Ví dụ trên macOS với Homebrew:

```sh
export JAVA_HOME="$(brew --prefix openjdk@17)/libexec/openjdk.jdk/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
git submodule update --init --recursive
./gradlew --version
```

Nếu dùng Linux, đặt `JAVA_HOME` và `ANDROID_HOME` theo nơi cài JDK và SDK. Khi có Android Command-line Tools trong PATH, cài các thành phần còn thiếu bằng `sdkmanager "platforms;android-34" "build-tools;30.0.3"`. Lần build đầu cần Internet và có thể mất vài phút.

`MediaServiceCore`, `SharedModules` và `MediaServiceCore/SharedModules` phải khớp commit mà repo cha tham chiếu. Dấu trừ đầu dòng trong kết quả `git submodule status --recursive` nghĩa là module chưa được lấy về. Dấu cộng nghĩa là commit hiện tại khác commit đã ghim. Xem diff trước khi thay đổi. Không dùng `git submodule update --remote` cho một bản build thông thường.

## 3. Vị trí cần tìm khi thay đổi tính năng

| Phần việc | Nơi bắt đầu |
| --- | --- |
| Menu và thứ tự mặc định | `common/.../app/presenters/service/SidebarService.java`, `BrowsePresenter.java` |
| Phím OK, di chuyển và giao diện menu | `smarttubetv/.../ui/browse/BrowseFragment.java`, `IconHeaderItemPresenter.java`, `res/layout/icon_header_item.xml` |
| Thẻ video và kích thước lưới | `VideoCardPresenter.java`, `GridFragmentHelper.java`, `MainUIData.java`, `smarttubetv/src/main/res/values/dimens.xml` |
| Màn hình mã TV | `AddDevicePresenter.java`, `AddDeviceActivity.java`, `res/layout/add_device.xml` |
| Phát hiện qua LAN | `RemoteControlData.java`, `RemoteControlSettingsPresenter.java`, `Utils.updateRemoteControlService`, `RemoteControlService.java`, `DialServer.java` |
| Nhận lệnh từ điện thoại | `RemoteController.java` và dịch vụ Lounge trong `MediaServiceCore/youtubeapi` |
| Kiểm tra phiên bản | `SplashPresenter` → `BootDialogPresenter` → `AppUpdatePresenter` → `SharedModules/appupdatechecker2` |
| Đóng gói, ký và CI | `smarttubetv/build.gradle`, `.github/workflows/CI.yml` |

Các lớp Java của ứng dụng nằm dưới `src/main/java/com/liskovsoft/smartyoutubetv2/` trong module tương ứng, tiếp đến là `common/` hoặc `tv/`. Dùng `rg --files | grep 'DialServer.java'` để tìm đường dẫn đầy đủ. Phần lớn chuỗi dùng chung nằm ở `common/src/main/res/values/strings.xml` và `values-vi/strings.xml`.

## 4. Quy tắc giao diện và dữ liệu

1. Đảm bảo người dùng có thể đi đến mọi nút bằng D-pad, thấy rõ mục đang chọn, nhấn OK để thực hiện và Back để quay lại đúng màn hình. Kiểm tra nhấn giữ và thao tác chạm khi thay đổi xử lý phím.
2. Chỉ di chuyển qua mục Ghép điện thoại phải không tạo mã hay thay đổi tùy chọn. Cả nút OK và nút ở khung nội dung đều phải qua kiểm tra mật khẩu Cài đặt nếu có.
3. Kiểm tra tương phản của chữ và biểu tượng trên cả nền thường và nền focus. Không tô màu lên ảnh kênh tải từ mạng. Thử tiếng Việt có dấu, nhãn dài, bố cục TV 960 × 540 dp và cỡ chữ lớn.
4. Thêm chuỗi mặc định và bản dịch tiếng Việt cùng lúc. Không hardcode nội dung giao diện trong Java. Giữ nguyên dấu định dạng và thứ tự đối số khi dịch.
5. Tôn trọng các mục đã ghim, đổi tên, sắp xếp hoặc ẩn theo hồ sơ. Không đổi số ID đã lưu. `SECTION_PAIR_PHONE` dùng ID 29. Tại `SidebarService`, trường thứ tư của dữ liệu lưu đánh dấu đã thêm nút cho hồ sơ cũ. Không ghim lại sau khi người dùng bỏ ghim.
6. Mục Trẻ em là một danh mục nội dung. Khi sửa chức năng dành cho trẻ, kiểm tra riêng chế độ trẻ em, mật khẩu tài khoản và mật khẩu Cài đặt. Không coi việc mở danh mục là bật kiểm soát của phụ huynh.

## 5. Chẩn đoán truyền video

### Tìm TV tự động

Trên Android TV 5 trở lên, cấu hình mới bật DIAL. Tùy chọn đã lưu ở chỉ số 8 của `device_link_data` được giữ nguyên. Định danh thiết bị ở chỉ số 9 cần ổn định qua các lần khởi động. Không tự bật lại tính năng mà người dùng đã tắt. Điện thoại cùng mạng có thể gửi video tới TV khi bật DIAL, nên hướng dẫn người dùng tắt tính năng trên mạng dùng chung không tin cậy.

- Giữ hai tùy chọn ghép bằng mã và DIAL độc lập. Dịch vụ nhận lệnh phải còn chạy nếu một trong hai đang bật. Khi tùy chọn thay đổi, gửi lại intent để `onStartCommand` áp dụng trạng thái mới ngay cả khi dịch vụ đã chạy.
- Khi không còn phương thức nào bật, dừng dịch vụ, đóng socket và trả multicast lock. Kiểm tra thao tác xóa toàn bộ thiết bị liên kết.
- SmartTube nhận SSDP M-SEARCH trên UDP 1900 cho nhóm 239.255.255.250. Phản hồi LOCATION phải trỏ đúng IPv4 và cổng HTTP đang lắng nghe. Ưu tiên TCP 8765, nếu bị chiếm dùng cổng hệ điều hành cấp. Không mở cổng trên router.
- Điện thoại đọc `/dd.xml`, sau đó dùng header `Application-URL` để truy vấn `/apps/YouTube`. Chỉ phục vụ thiết bị trên mạng con phù hợp. Giữ kiểm tra địa chỉ, giới hạn đầu vào, timeout và cơ chế dừng khi đổi mạng.
- Nếu điện thoại không thấy TV, mở ứng dụng trên TV, kiểm tra DIAL, quyền mạng cục bộ của YouTube nếu hệ điều hành có hỏi, cùng mạng con IPv4, Wi-Fi khách, VPN, cách ly thiết bị và chuyển tiếp multicast giữa Ethernet và Wi-Fi. Thử tắt rồi bật lại DIAL, sau đó mở lại danh sách Truyền. Không giả định mọi phiên bản YouTube hỗ trợ cùng giao thức.
- Trên thiết bị thử nghiệm được phép, dùng `adb logcat -s DialServer RemoteControlService RemoteController` để phân biệt lỗi mở socket, không có LAN và lỗi phiên điều khiển. Log có thể bị tắt trên release. Che dữ liệu nhạy cảm trước khi chia sẻ.

### Ghép bằng mã TV

Trên TV chọn **Ghép điện thoại → OK**. Trên điện thoại chọn **YouTube → Truyền → Liên kết bằng mã TV**. Mã lấy từ dịch vụ YouTube, không tự sinh mã trong app. Nếu hết hạn hoặc lỗi mạng, thử **Lấy mã mới**. Kiểm tra hủy yêu cầu cũ khi tải lại và khi đóng màn hình. Quyền hiển thị trên ứng dụng khác có thể cần để đưa trình phát lên từ nền.

Nếu ghép mã thành công nhưng không tìm thấy TV, kiểm tra đường SSDP và HTTP trước. Nếu TV xuất hiện mà không phát video, kiểm tra đăng ký mã của ứng dụng gửi và luồng lệnh Lounge. Khi báo kết quả, phân biệt kiểm thử loopback, kiểm thử giả lập và kiểm thử với điện thoại cùng TV thật.

## 6. Build và kiểm thử

Chạy từ thư mục gốc. Lệnh build nhanh cho bản stable:

```sh
./gradlew :smarttubetv:assembleStstableDebug
```

Kiểm tra riêng tính năng tìm TV:

```sh
./gradlew :common:testStstableDebugUnitTest --tests '*Dial*'
```

Kiểm tra đầy đủ như CI:

```sh
./gradlew --no-daemon --max-workers=3 \
  :common:testStstableDebugUnitTest \
  :smarttubetv:testStstableDebugUnitTest :smarttubetv:testStbetaDebugUnitTest \
  :smarttubetv:assembleStstableDebug :smarttubetv:assembleStbetaDebug
./gradlew --no-daemon --max-workers=3 \
  :smarttubetv:lintStstableRelease :smarttubetv:lintStbetaRelease
```

- Xem báo cáo ở `common/build/reports/tests/`, `smarttubetv/build/reports/tests/` và `smarttubetv/build/reports/lint-results-*.html`. Bổ sung test hồi quy cho thay đổi hành vi. Không bỏ test hay tắt lint để làm xanh CI.
- `DialDiscoveryTest` dùng loopback và mô phỏng cổng HTTP đã có ứng dụng khác sử dụng. Nếu test lỗi, kiểm tra cổng TCP 8765 và UDP 1900 trên máy thử. Không dừng tiến trình của người dùng để giành cổng.
- APK test ở `smarttubetv/build/outputs/apk/ststable/debug/` và `stbeta/debug/`. Chọn tệp kết thúc bằng `_universal.apk` nếu chưa biết kiến trúc TV. Chỉ cài lên thiết bị đã được cho phép.
- Kiểm thử thật khi có thiết bị: cài mới, nâng cấp từ bản đã ký trước, chuyển hồ sơ, di chuyển menu, nhập mã, truyền video, tạm dừng, tua, ngắt kết nối, tắt DIAL trong khi vẫn ghép bằng mã, đổi mạng và đánh thức TV. Kiểm tra lại bằng mạng dây nếu có.
- Nếu gặp `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, kiểm tra mã gói và chứng chỉ. Không tự gỡ ứng dụng hoặc xóa dữ liệu để khắc phục.

## 7. GitHub Actions, ký APK và cập nhật

Mỗi push lên một nhánh chạy **Build SmartTube Family APK**. Có thể chạy thủ công qua **Actions → Build SmartTube Family APK → Run workflow**. Commit chỉ nằm trên máy sẽ chưa kích hoạt Actions. Kiểm tra đúng SHA ở lần chạy rồi tải artifact trong trang Summary.

- `SmartTube-Family-debug-<run>` chứa hai APK universal để thử. Máy chạy CI có thể tạo khóa debug mới mỗi lần. Không đưa APK debug vào GitHub Release.
- `reports-<run>` chứa báo cáo kiểm thử và lint đã sinh.
- `SmartTube-Family-release-<run>` chỉ được tạo trên master với cấu hình ký. CI đọc bốn **Actions secrets** trong **Settings → Secrets and variables → Actions**. `SIGNING_KEY` là nội dung keystore mã hóa Base64 một dòng, `ALIAS` là bí danh khóa, `KEY_STORE_PASSWORD` và `KEY_PASSWORD` là hai mật khẩu tương ứng. Base64 không bảo vệ bí mật. Chỉ quản trị viên được phép cấu hình khóa. Không đăng giá trị trong issue, chat hay log.
- Thiếu `SIGNING_KEY` thì CI vẫn build debug. Nếu có khóa mà thiếu cấu hình còn lại, sửa secret và chạy lại. Không thay khóa ký đang dùng bằng khóa mới để xử lý lỗi build.
- Máy cá nhân dùng `keystore.properties` ở gốc repo. Các trường là `storeFile`, `storePassword`, `keyAlias`, `keyPassword`. Đường dẫn tương đối của `storeFile` được tính từ `smarttubetv/`. Sao lưu keystore và mật khẩu trong kho an toàn ngoài repo. Không commit các tệp này.

### Trước khi phát hành

1. Khi push lên `master`, CI tự cộng số lần chạy vào `versionCode` và `versionName`, rồi job `release` xuất bản cả bốn tệp. Các bước dưới đây dành cho phát hành thủ công: truyền `-PbuildNumber=<số>` lớn hơn lần chạy CI gần nhất. Không giảm `versionCode` gốc trong `smarttubetv/build.gradle`. Trình cập nhật so sánh số nguyên `versionCode`. Không đổi mã gói, khóa ký hoặc địa chỉ tìm kiếm Android TV khi cập nhật thông thường.
2. Build bằng `./gradlew :smarttubetv:familyRelease -Pchangelog="Mô tả thay đổi"` hoặc dùng artifact release từ đúng commit đã kiểm tra. Lệnh tạo thư mục `smarttubetv/build/outputs/family/<versionName>/`.
3. Kiểm tra từng APK bằng `apksigner verify --verbose --print-certs <apk>` và `aapt dump badging <apk>`. So sánh chứng chỉ với bản đã phát hành, đối chiếu mã gói, phiên bản, tên tệp với JSON và kiểm tra `package.downloadUrl`.
4. Khi được yêu cầu phát hành, tải **cả bốn tệp** lên cùng một GitHub Release công khai trong `huythedev/SmartTube`. Giữ nguyên tên tệp, không tải nguyên ZIP thay cho các tệp. Chọn bản này làm Latest sau khi đủ tệp. Không dùng bản nháp hoặc prerelease cho đường dẫn Latest.
5. Kiểm tra tải được JSON và APK khi chưa đăng nhập GitHub. Trên TV cài phiên bản cũ cùng chữ ký, vào **Cài đặt → Giới thiệu → Kiểm tra bản cập nhật**. Xác nhận cài đặt giữ hồ sơ và bản mới không đề nghị cập nhật lại chính nó.

| Kênh | Mã gói | Tệp dưới `https://github.com/huythedev/SmartTube/releases/latest/download/` |
| --- | --- | --- |
| Stable | `io.github.huythedev.smarttube.stable` | `latest.json` và `SmartTube_stable_<versionName>_universal.apk` |
| Beta | `io.github.huythedev.smarttube.beta` | `latest-beta.json` và `SmartTube_beta_<versionName>_universal.apk` |

Cấu hình nguồn nằm ở `common/src/ststable/res/values/update_urls.xml` và `common/src/stbeta/res/values/update_urls.xml`. Đừng trộn hai kênh hoặc đổi nguồn cập nhật F-Droid. Khi kiểm tra thủ công báo 404, xem release Latest có đủ tệp hay chưa. Nếu lần chạy trên `master` không tạo release, kiểm tra bốn secret ký và job `release`.

## 8. Bàn giao

Trước khi commit, kiểm tra `git diff --stat`, `git diff --cached --name-status` và `git -c core.whitespace=cr-at-eol diff --cached --check`. Không stage tệp sinh ra, dữ liệu thử nghiệm cá nhân hay thay đổi con trỏ submodule ngoài phạm vi. Sau khi push, theo dõi đúng workflow của commit đến khi kết thúc, đọc log bước lỗi nếu có và kiểm tra danh sách artifact. Báo lại SHA, liên kết lần chạy, nơi lấy APK, kết quả kiểm thử và những việc chưa kiểm chứng trên TV thật.

### Mẫu ghi chú cho agent tiếp theo

Cập nhật mục tương ứng trong HANDOFF.md. Xóa giả thuyết đã bị bác bỏ và thay trạng thái cũ bằng kết quả đã xác minh. Trước khi nêu một kết quả, kiểm tra đúng commit, flavor, loại build và thiết bị.

- **Mốc kiểm tra** — ngày, nhánh, commit thay đổi mã ứng dụng, phiên bản, mã phiên bản.
- **Đã hoàn tất** — hành vi đã thay đổi, tệp liên quan, lựa chọn cần giữ và lý do.
- **Bằng chứng** — lệnh đã chạy, số test, mã lỗi nếu có, URL run, loại sự kiện, tên artifact và chữ ký công khai nếu liên quan.
- **Còn mở** — triệu chứng quan sát được, cách tái hiện, bước đã thử, điều chưa biết. Phân biệt lỗi tại máy, trên Actions và trên TV.
- **Việc tiếp theo** — một hành động cụ thể có thể thực hiện ngay và cách xác định đã xong. Ghi rõ khi cần TV thật, quyền quản trị hoặc yêu cầu xuất bản.
- **Phạm vi bàn giao** — thay đổi chưa commit nếu có, tệp chỉ tồn tại trên máy và dữ liệu không được đưa lên repo. Không chép nội dung bí mật vào ghi chú.

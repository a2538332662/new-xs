/**
 * 将 App 发行资源导出到 local-android-export/，便于放入 Android 离线 SDK 工程的 assets。
 * 目录约定参考：simpleDemo/src/main/assets/apps/<AppID>/www
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const buildApp = path.join(root, 'dist', 'build', 'app');
const manifestPath = path.join(root, 'src', 'manifest.json');

if (!fs.existsSync(buildApp)) {
  console.error('[export-android-local] 请先执行: npm run build:app-android');
  process.exit(1);
}

const manifest = JSON.parse(fs.readFileSync(manifestPath, 'utf8'));
const appid = manifest.appid || '__UNI__XXXXXXX';
const outRoot = path.join(root, 'local-android-export', 'assets', 'apps', appid, 'www');

fs.mkdirSync(outRoot, { recursive: true });
fs.cpSync(buildApp, outRoot, { recursive: true });

const readme = path.join(root, 'local-android-export', 'README.txt');
const text = `ClashCube — Android 本地（离线）打包说明
========================================

本目录由 npm run export:android-local 生成。

一、已生成的资源路径（复制到离线工程时对照用）
  assets/apps/${appid}/www/
  内容与项目 dist/build/app 一致（uni-app 前端资源）。

二、你需要在本机准备的环境（官方要求）
  1. Android Studio（建议官网最新稳定版）
  2. JDK 17（或文档当前要求版本）
  3. 下载「App 离线 SDK」：
     https://nativesupport.dcloud.net.cn/AppDocs/download/android.html
  4. SDK 3.1.10+ 需在 DCloud 申请 AppKey：
     https://nativesupport.dcloud.net.cn/AppDocs/usesdk/appkey.html
     并在原生 AndroidManifest.xml 的 application 下配置 meta-data dcloud_appkey。

三、推荐流程（与官方一致）
  1. 解压离线 SDK，使用其中的 HBuilder-Integrate-AS（或按文档「方式二：导入工程」）。
  2. 用 Android Studio 打开该工程，按文档配置 libs、aar、build.gradle、AndroidManifest（Pandora 入口 Activity 等）。
  3. 将本目录下整个 assets 目录合并到工程的 src/main/assets/
     （若工程中已有 apps 目录，请用本目录的 apps/${appid}/www 覆盖对应应用 www）。
  4. applicationId / 包名与 manifest 中 app-plus.distribute.android.packagename 一致（当前为 io.clashcube.app）。
  5. Gradle 同步后 Build -> Build Bundle(s) / APK(s) 生成 APK。

四、详细图文与版本要求（以官网为准）
  https://nativesupport.dcloud.net.cn/AppDocs/usesdk/android.html

五、与云打包的关系
  本地打包不经过 DCloud 云队列；「没有打包信息」是云打包状态查询问题，与本地 Gradle 出包无关。
`;

fs.writeFileSync(readme, text, 'utf8');
console.log(`[export-android-local] → ${path.relative(root, outRoot)}`);
console.log(`[export-android-local] 说明见: local-android-export/README.txt`);

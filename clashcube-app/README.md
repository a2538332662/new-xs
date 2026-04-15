## ClashCube App (uni-app Vue3)

本目录已将原 `clashcube-app` H5（React）改造成 **uni-app（Vue3）** 工程结构，目标是可编译：
- **H5**
- **微信小程序（mp-weixin）**
- **安卓 App（APK）**

### 本地运行

安装依赖：

```bash
cd /Users/alfredtianbang/Desktop/ClashCube/clashcube-app
npm install
```

H5（端口 3200）：

```bash
npm run dev:h5
```

微信小程序开发（编译产物用于导入微信开发者工具）：

```bash
npm run dev:mp-weixin
```

### 构建

H5：

```bash
npm run build:h5
```

微信小程序：

```bash
npm run build:mp-weixin
```

安卓（app-android / app-plus）：

```bash
npm run build:app-android
```

### 页面结构
- tabBar：`pages/dashboard/index`、`pages/ai/index`、`pages/settings/index`
- 其他页面：`pages/login`、`pages/register`、`pages/subscription`、`pages/payment`、`pages/network`、`pages/firmware`、`pages/security`、`pages/language`、`pages/profile`

### AI 助手说明
当前 AI 为 **前端本地 Mock**（保留聊天 UI/图片选择/停止/历史缓存），后续接入真实 AI 时建议走服务端代理，避免把 Key 放到端侧。

<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://github.com/user-attachments/assets/0aa67016-6eaf-458a-adb2-6e31a0763ed6" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/49dbcd7e-5e05-458b-aba7-04ce8b43749f

## Run Locally

**Prerequisites:**  Node.js


1. Install dependencies:
   `npm install`
2. Set the `GEMINI_API_KEY` in [.env.local](.env.local) to your Gemini API key
3. Run the app:
   `npm run dev`

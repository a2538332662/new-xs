# ClashCube Mini Program Release Checklist

This checklist is for releasing `clashcube-app` to WeChat Mini Program production.

## 1. Environment and domain

- Confirm the production API domain is `https://api.arborverse.cn`.
- Confirm the domain has a valid HTTPS certificate and can be accessed normally.
- Confirm WeChat Mini Program admin has added `https://api.arborverse.cn` to `request` legal domains.
- If the app uses file upload, file download, or WebSocket, add the related domains to the corresponding legal domain lists too.

## 2. Local project config

- In `clashcube-app/.env`, set:

```env
VITE_API_BASE_URL=https://api.arborverse.cn
```

- Do not rely on editing `dist/build/mp-weixin` by hand. Always rebuild.
- The repo keeps the default fallback API base in `clashcube-app/src/config/api.ts`.

## 3. Build the Mini Program package

Run from `D:\Users\ClashCube-main\clashcube-app`:

```powershell
npm install
npm run build:mp-weixin
```

Then open this directory in WeChat DevTools:

```text
D:\Users\ClashCube-main\clashcube-app\dist\build\mp-weixin
```

## 4. Pre-release verification in WeChat DevTools

- Clear cache and recompile before final verification.
- Confirm login and registration work.
- Confirm API requests go to `https://api.arborverse.cn`.
- Confirm no request still points to an old IP or test domain.
- Confirm image upload, file upload, and chat streaming work if those features are used.
- Confirm there is no mock account, test copy, or debug-only feature exposed to users.
- Confirm the project is using the correct production Mini Program `AppID`.

## 5. WeChat platform checks

- Confirm the Mini Program category matches the actual product.
- Confirm privacy policy and user agreement are ready and consistent with the app behavior.
- Confirm any user data collection, device info usage, or AI/chat capability is described in privacy disclosures if required.
- Confirm all icons, app name, screenshots, and release notes are ready for review.

## 6. Upload and submit for review

In WeChat DevTools:

- Click `Upload`.
- Fill in the version number.
- Fill in a clear upload description.

In WeChat Official Account / Mini Program admin:

- Open `Version Management`.
- Select the uploaded development version.
- Fill in feature description, testing notes, and any required review materials.
- Submit for review.

## 7. After approval

- Publish the approved version.
- Smoke test the production Mini Program immediately after release.
- Verify key paths again: login, main page, API requests, upload, and chat.

## 8. Common pitfalls

- `.env` is ignored by Git, so changing it locally does not update the repo.
- `dist/` is ignored by Git, so old build output can remain in WeChat DevTools until you rebuild and reload the project.
- If WeChat DevTools still behaves like the old build, re-open the generated `dist/build/mp-weixin` directory and clear cache.
- If requests fail after release, first check legal domains in WeChat admin before debugging frontend code.

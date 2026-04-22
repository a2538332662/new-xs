const uni = require('@dcloudio/vite-plugin-uni');
const fs = require('node:fs');
const path = require('node:path');
const { defineConfig, loadEnv } = require('vite');

function trimAppIndexHtmlOnDisk() {
  if (process.env.UNI_PLATFORM !== 'app') return;
  const out = process.env.UNI_OUTPUT_DIR;
  if (!out) return;
  const file = path.join(out, 'index.html');
  if (!fs.existsSync(file)) return;
  const raw = fs.readFileSync(file, 'utf8');
  const end = raw.indexOf('</html>');
  if (end === -1) return;
  const fixed = raw.slice(0, end + '</html>'.length);
  if (fixed !== raw) fs.writeFileSync(file, fixed, 'utf8');
}

function fixUniAppAndroidIndexHtml() {
  return {
    name: 'fix-uni-app-android-index-html',
    apply: 'build',
    writeBundle() {
      trimAppIndexHtmlOnDisk();
    },
    closeBundle() {
      trimAppIndexHtmlOnDisk();
    },
  };
}

module.exports = defineConfig(({ mode }) => {
  const env = loadEnv(mode, path.resolve(process.cwd()), '');
  const fallbackProxyTarget = 'https://api.arborverse.cn';
  const proxyTarget = (
    env.VITE_DEV_API_PROXY
    || env.VITE_API_BASE_URL
    || fallbackProxyTarget
  ).trim().replace(/\/+$/, '');
  const uniFactory = (uni && uni.default) ? uni.default : uni;
  const uniResolved = uniFactory();
  const uniPlugins = Array.isArray(uniResolved) ? uniResolved : [uniResolved];

  const platform = process.env.UNI_PLATFORM || 'h5';
  const hmrHostOverride = (env.VITE_DEV_SERVER_HOST || '').trim();

  let hmr;
  if (platform === 'h5') {
    hmr = hmrHostOverride
      ? { protocol: 'ws', host: hmrHostOverride, port: 3200, clientPort: 3200 }
      : { clientPort: 3200 };
  } else {
    hmr = hmrHostOverride
      ? { protocol: 'ws', host: hmrHostOverride, port: 3200, clientPort: 3200 }
      : { protocol: 'ws', host: 'localhost', port: 3200, clientPort: 3200 };
  }

  return {
    plugins: [].concat(uniPlugins, fixUniAppAndroidIndexHtml()),
    server: {
      port: 3200,
      host: '0.0.0.0',
      strictPort: true,
      hmr: hmr,
      watch: {
        ignored: ['**/node_modules/**', '**/dist/**'],
      },
      ...(proxyTarget
        ? {
            proxy: {
              '/api': {
                target: proxyTarget,
                changeOrigin: true,
              },
            },
          }
        : {}),
    },
  };
});

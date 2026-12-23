// The main paths, on a phone and a computer, against the site as it is published (_site).
const { defineConfig, devices } = require('@playwright/test');

const PORT = 8137;
module.exports = defineConfig({
  testMatch: '*.spec.js',
  fullyParallel: true,
  forbidOnly: true,
  retries: 0, // a test that fails now and then is repaired, not repeated
  reporter: 'list',
  use: { baseURL: `http://127.0.0.1:${PORT}/`, permissions: ['clipboard-read', 'clipboard-write'] },
  projects: [
    { name: 'phone', use: { ...devices['Pixel 7'] } },
    { name: 'computer', use: { ...devices['Desktop Chrome'] } },
  ],
  webServer: { command: `python3 -m http.server ${PORT} --bind 127.0.0.1 -d ../_site`, port: PORT, stderr: 'ignore' },
});

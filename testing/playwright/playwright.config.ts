import { defineConfig, devices } from '@playwright/test';
export default defineConfig({ testDir: './specs', fullyParallel: true, reporter: 'list', use: { baseURL: process.env.BASE_URL ?? 'http://127.0.0.1:5173', trace: 'retain-on-failure' }, projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }] });

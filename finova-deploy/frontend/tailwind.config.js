/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      fontFamily: { sans: ['Inter', 'system-ui', 'sans-serif'] },
      colors: {
        navy: { 50: '#eef2fa', 100: '#d9e2f3', 700: '#14306b', 800: '#0e2457', 900: '#0a1a40', 950: '#06112b' },
        royal: { 50: '#eef3ff', 100: '#dbe6ff', 500: '#3b6df0', 600: '#2a5bd7', 700: '#2149b0' },
        accent: { 50: '#e7faf5', 100: '#c5f3e7', 500: '#14b8a6', 600: '#0d9488', 700: '#0f766e' },
      },
      boxShadow: { card: '0 1px 2px rgba(10,26,64,.04), 0 4px 16px rgba(10,26,64,.06)' },
    },
  },
  plugins: [],
};

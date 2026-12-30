/** The docs site's Tailwind. Classes are found in the page, the scripts and the Markdown. */
module.exports = {
  content: ['../docs/index.html', '../docs/app.js', '../docs/live.js', '../docs/home.js', '../docs/run.js', '../docs/content/**/*.md'],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        // warm greys, the same as the variables in docs/style.css
        slate: { 50: '#f9f9f8', 100: '#f1f0ef', 200: '#e2e1de', 300: '#cfceca', 400: '#a3a29b', 500: '#6f6d66', 600: '#5b5a54', 700: '#494844', 800: '#31312e', 900: '#21201c', 950: '#111110' },
        brand: { 50: '#fff2f0', 100: '#ffe1dc', 200: '#ffc7bd', 300: '#ffa08f', 400: '#ff6a52', 500: '#ff2d20', 600: '#ea1f12', 700: '#c4170c', 800: '#a1170f', 900: '#851a13' },
        ink: { DEFAULT: '#1b1b18', soft: '#706f6c' },
        night: { DEFAULT: '#161615', card: '#1e1e1c', line: '#3e3e3a' },
      },
      fontFamily: {
        sans: ['"Instrument Sans"', 'ui-sans-serif', 'system-ui', '-apple-system', 'Segoe UI', 'Roboto', 'sans-serif'],
        mono: ['"JetBrains Mono"', 'ui-monospace', 'SFMono-Regular', 'Menlo', 'Consolas', 'monospace'],
      },
    },
  },
  plugins: [require('@tailwindcss/typography')],
};

/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#eefaf6',
          100: '#d5f2e7',
          200: '#aee4d0',
          300: '#7ad0b3',
          400: '#43b492',
          500: '#209876',
          600: '#13795e',
          700: '#10614c',
          800: '#104d3e',
          900: '#0e3f34',
        },
      },
    },
  },
  plugins: [],
};

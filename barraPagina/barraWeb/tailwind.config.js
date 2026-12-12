/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,jsx}"],
  theme: {
    extend: {
      colors: {
        primary: "#16171D",
        secondary: "#3A3C47",
        brand: "#ED7D3A",
        cta: "#C95A1B",
        "cta-hover": "#A94914",
        surface: "#F5F5F2",
        text: "#1E1F25",
        muted: "#5F6370",
        border: "#E6E6E1",
        success: "#1F7A4A",
        danger: "#B91C1C",
      },
      fontFamily: {
        sans: ["Plus Jakarta Sans", "system-ui", "sans-serif"],
      },
      borderRadius: {
        md: "8px",
        lg: "12px",
      },
    },
  },
  plugins: [],
};

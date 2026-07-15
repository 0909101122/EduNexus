const { createJiti } = require("../../../node_modules/.pnpm/jiti@2.6.1/node_modules/jiti/lib/jiti.cjs")

const jiti = createJiti(__filename, {
  "interopDefault": true,
  "alias": {
    "@vben/tailwind-config": "D:/business-integration/teacher-web/internal/tailwind-config"
  },
  "transformOptions": {
    "babel": {
      "plugins": []
    }
  }
})

/** @type {import("D:/business-integration/teacher-web/internal/tailwind-config/src/postcss.config.js")} */
module.exports = jiti("D:/business-integration/teacher-web/internal/tailwind-config/src/postcss.config.ts")
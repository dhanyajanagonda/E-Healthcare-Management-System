// Global configuration. Change API_BASE when the Spring Boot backend is running / deployed.
// USE_MOCK = true  -> the whole UI runs in the browser (localStorage), no backend needed.
// USE_MOCK = false -> the UI calls the real Spring Boot REST API at API_BASE.
window.APP_CONFIG = {
  API_BASE: "http://localhost:8080/api",
  USE_MOCK: false,
  CANCEL_BEFORE_HOURS: 2   // business rule: patient can cancel only up to N hours before the slot
};

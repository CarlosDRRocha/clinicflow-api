export const environment = {
  // Em dev, o proxy (proxy.conf.json) encaminha /api para http://localhost:8080.
  // Em producao, sirva o frontend na mesma origem da API ou configure CORS na API.
  apiUrl: '/api/v1',
};

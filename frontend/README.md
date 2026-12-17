# ClinicFlow — frontend (Angular + TypeScript)

Interface web de agendamento para a API multi-tenant do ClinicFlow
(Java 21, Spring Boot 3, PostgreSQL, JWT), neste repositório.

> Fork de [dimitrimonteiro/clinicflow-api](https://github.com/dimitrimonteiro/clinicflow-api),
> com crédito ao autor original da API. Este frontend foi adicionado no fork
> de [CarlosDRRocha](https://github.com/CarlosDRRocha).

## O que tem

- Angular 22 + TypeScript strict, componentes standalone, rotas lazy-loaded
- Login com JWT da própria API (`POST /api/v1/auth/login`); o tenant vem do
  claim `tenantId` do token, sem header nem subdomínio
- **Agenda do dia**: lista por data, novo agendamento (profissional, paciente,
  data, hora e duração) e cancelamento; conflitos retornam `409` da API e
  são mostrados em toast
- **Profissionais** e **pacientes**: listagem, cadastro e edição
  (profissionais: escrita só para `ADMIN`, como a API exige)
- Toasts de sucesso/erro, tema claro/escuro persistido, UI em PT-BR
- Erros RFC 7807 (`problem+json`) traduzidos para mensagens legíveis

## Rodando localmente

Pré-requisitos: Node 24 e a API rodando em `http://localhost:8080`
(veja o README da raiz; o seed demo traz usuários admin/recepção).

```bash
cd frontend
npm ci
npm start        # http://localhost:4200, com proxy /api -> localhost:8080
npm run test:ci  # testes unitários
npm run build    # build de produção em dist/
```

A API não tem CORS configurado: em desenvolvimento o `proxy.conf.json`
resolve; em produção, sirva o frontend na mesma origem da API ou adicione
CORS na API.

## Lacunas conhecidas

- A API não expõe disponibilidade/horários livres, remarcação nem conclusão
  de agendamento — a UI usa data/hora + duração e trata o `409`.
- Sem registro de usuário nem refresh token (a API não oferece); o JWT dura 1h.
- Sem testes e2e e ainda não validado de ponta a ponta contra API + banco reais.

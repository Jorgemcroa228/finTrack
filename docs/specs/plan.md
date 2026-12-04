# Plan 000
## Backend
-
## Frontend
- Crear /frontend con ng new (standalone, sin SSR).- Configurar HttpClient en app.config.ts.- AppComponent llama a /api/sunny y muestra el resultado.
## Pruebas- Backend: test/sunny.test.js → GET /api/sunny devuelve 200 y { status: 
"ok" }.- Frontend: app.spec.ts → el componente muestra "TodoLite" (HttpClient 
simulado).
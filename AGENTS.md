# AGENTS.md

finTrack: sistema de gestion de gastos personales.

## Documentación
- Producto: docs/product.md
- Stack: docs/tech-stack.md
- Arquitectura: docs/architecture.md
- Specs: docs/specs/NNN-nombre/

## Flujo de trabajo
1. No escribas código sin una spec aprobada.
2. Antes de programar, escribe plan.md (con su sección de Pruebas) y tasks.md 
en la carpeta de la spec.
3. Haz una task a la vez, con sus pruebas, y márcala con [x] solo si las 
pruebas pasan.

## Comandos
 - Backend: cd backend && ./mvnw spring-boot:run (puerto 3000)
 - Pruebas backend: cd backend && ./mvnw test
 - Frontend: cd frontend && npm start (puerto 4200)
 - Pruebas frontend: cd frontend && ng test
 - Agente IA (spec 012, LangChain + FastAPI): cd ai-agent && .venv/Scripts/python -m uvicorn app.main:create_app --factory --port 8000
 - Pruebas agente IA: cd ai-agent && .venv/Scripts/python -m pytest
## Reglas
- Toda spec debe tener pruebas unitarias.
- No agregues dependencias sin preguntar.
- Código y nombres en inglés, docs en español.
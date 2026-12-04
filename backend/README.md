# finTrack - Backend

API REST en Java (Spring Boot) en `http://localhost:3000/api`.

## Base de datos (una sola vez)
Con MySQL 8 arrancado, entra como administrador (`mysql -u root -p`) y ejecuta,
cambiando la contraseña:

```sql
CREATE DATABASE fintrack CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'fintrack_app'@'localhost' IDENTIFIED BY 'cambia-esta-clave';
GRANT ALL PRIVILEGES ON fintrack.* TO 'fintrack_app'@'localhost';
FLUSH PRIVILEGES;
```

El esquema (tablas) lo crea Flyway al arrancar, con los archivos de
`src/main/resources/db/migration`. No se borra al reiniciar.

## Variables de entorno
| Variable | Por defecto | Descripción |
|----------|-------------|-------------|
| `DB_URL` | `jdbc:mysql://localhost:3306/fintrack` | URL JDBC de MySQL |
| `DB_USER` | `fintrack_app` | Usuario de la base |
| `DB_PASSWORD` | (vacío) | Contraseña del usuario |

PowerShell:
```powershell
$env:DB_PASSWORD = "cambia-esta-clave"
```

## Comandos
- Levantar: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`)
- Pruebas: `./mvnw test` (no necesitan MySQL)

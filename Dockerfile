

WORKDIR /app

# Instalar dependencias del sistema necesarias para compilar ciertas librerías de Python si hiciera falta
RUN apt-get update && apt-get install -y \
    build-essential \
    && rm -rf /var/lib/apt/lists/*

# Instalar la librería de Gemini directamente
RUN pip3 install --no-cache-dir google-generativeai flask requests

# Copiar el módulo de Inteligencia Artificial (tu script de Python)
# Asegúrate de que en esta ruta esté tu archivo ejecutable de Python (ej: app.py o ia.py)
COPY src/main/java/com/sistema/puntoventas/util/ia_sql ./util/ia_sql

# Carpeta persistente para SQLite
RUN mkdir -p /app/db

# Exponer el puerto 5000 para que la app de JavaFX se conecte por red
EXPOSE 5000

# Cambiar el directorio de trabajo a donde está tu script de Python
WORKDIR /app/util/ia_sql



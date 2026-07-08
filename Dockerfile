

FROM maven:3.8.8-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

# Entorno de ejecución Web / GUI / Python
FROM bellsoft/liberica-openjdk-debian:17-cds
WORKDIR /app

ENV DEBIAN_FRONTEND=noninteractive

# Instalar dependencias gráficas, Python, Servidor VNC y noVNC (Navegador Web)
RUN apt-get update && apt-get install -y \
    python3 \
    python3-pip \
    xvfb \
    x11vnc \
    novnc \
    websockify \
    libgl1-mesa-glx \
    libgtk-3-0 \
    libasound2 \
    && rm -rf /var/lib/apt/lists/*

# Copiar el JAR compilado y sus dependencias
COPY --from=build /app/target/*.jar ./app.jar
COPY --from=build /app/target/lib/ ./lib/

# Copiar el módulo de Inteligencia Artificial
COPY src/main/java/com/sistema/puntoventas/util/ia_sql ./util/ia_sql

# Instalar librería de Gemini
RUN pip3 install --no-cache-dir --break-system-packages google-generativeai

# Carpeta persistente para SQLite
RUN mkdir -p /app/db

# Variables de entorno para simular la pantalla
ENV DISPLAY=:99
ENV RESOLUTION=1280x720x16

# Exponer el puerto web donde se abrirá el sistema en el navegador
EXPOSE 8080

# Comando de inicio seguro: Borra bloqueos antiguos de pantalla, arranca Xvfb, VNC, noVNC y Java
CMD rm -f /tmp/.X99-lock && \
    Xvfb :99 -screen 0 $RESOLUTION & \
    sleep 2 && \
    x11vnc -display :99 -nopw -forever -shared & \
    sleep 2 && \
    /usr/share/novnc/utils/launch.sh --vnc localhost:5900 --listen 8080 & \
    sleep 2 && \
    java -jar app.jar
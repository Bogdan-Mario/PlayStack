# Folosim o imagine de baza subtire cu Python
FROM python:3.11-slim

# Setam folderul de lucru in container
WORKDIR /app

# Copiem DOAR requirements.txt mai intai (astfel profitam de Layer Caching in Docker)
COPY requirements.txt .

# Instalam dependentele
RUN pip install --no-cache-dir -r requirements.txt

# Copiem restul codului aplicatiei
COPY vector_api.py .

# Expunem portul pe care il foloseste Gunicorn (5000)
EXPOSE 5000

# Porneste serverul Gunicorn care tine aplicatia Flask in viata
CMD ["gunicorn", "--bind", "0.0.0.0:5000", "vector_api:app"]

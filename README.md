# DAW 2025/2026 - Spring Semester 

**Team Members:**
- Afonso Santos 50484
- Daniel Dinis 50514
- Rodrigo Meneses 50542

---

## 📋 Requirements

Before running the project, ensure you have the following installed:

- **JVM** 
- **Node.js** 
- **Docker** 

---

## 🚀 Running the Project

### **Run with Docker Containers**

To build and start our db

```bash
./gradlew buildImageAll
./gradlew allUp
```

To stop all services:

```bash
./gradlew allDown
```

---

### **Running Backend**

To compile and build the backend:

```bash
./gradlew clean build
```

---

### **Running Frontend**

#### **Development Mode (with Vite)**

Navigate to the frontend directory and run:

```bash
cd code/js
npm install
npm run dev
```

#### **Production Mode (with Nginx)**

```bash
cd code/js
npm run build
```
```bash
cd code/jvm/backend
./gradlew ./buildImageAll
./gradlew ./allUp
```
Nginx is deployed on port 4000!
---

### **Running Tests**
Backend
```bash
cd code/jvm/backend
./gradlew clean build
```

Frontend
```bash
cd code/js
npx playwright install
npm run test
```

## 🛠️ Common Commands

| Command | Description |
|---------|-------------|
| `./gradlew buildImageAll` | Build all Docker images |
| `./gradlew allUP` | Start all containers |
| `./gradlew allDown` | Stop all containers |
| `./gradlew clean build` | Clean and build backend |
| `npm run dev` | Run frontend in development mode |

# 🚀 REST API Testing Platform

### Scalable | Multi-Dimensional | Java 21 | TestNG | Virtual Threads

---

## 🧠 Overview

This project is an **enterprise-grade API testing platform** designed for **distributed microservices systems**.

Unlike traditional test frameworks, this platform enables **multi-dimensional testing across environments, regions, domains, authentication strategies, and user types**—making it suitable for **globally distributed applications**.

It is built with a strong focus on:

* **Scalability**
* **Extensibility**
* **Parallel execution performance**
* **CI/CD integration**

---

## 🏗 Architecture Overview

```
Test Layer (TestNG)
   ↓
Service Layer (Domain Tests)
   ↓
Client Layer (ApiClient / Retryable / VirtualThread)
   ↓
Context Layer (ThreadLocal TestContext)
   ↓
Config Layer (YAML-based EnvironmentConfig)
   ↓
External APIs / Microservices
```

### Key Components

* **ApiClient Layer** → Handles HTTP interactions with retry & validation support
* **VirtualThreadApiClient** → Enables high-concurrency API execution using Java 21
* **TestContext** → Thread-safe execution context using ThreadLocal
* **EnvironmentConfig** → YAML-driven environment abstraction
* **Auth Strategies** → Pluggable authentication mechanisms (OAuth2, JWT, API Key, etc.)

---

## ⚙️ Architecture Decisions

### 1. Multi-Dimensional Testing Model

Traditional frameworks test per environment or suite.

This platform introduces a **multi-dimensional testing matrix**:

* Environment × Region × Domain × Language × User Type × Auth Type

👉 This enables:

* High coverage with minimal duplication
* Real-world simulation of global systems
* Config-driven test execution

---

### 2. ThreadLocal Context Management

Instead of passing parameters across layers:

* A **ThreadLocal TestContext** is used to maintain execution state

👉 Benefits:

* Cleaner test code
* Thread-safe parallel execution
* Simplified framework extensibility

---

### 3. Virtual Threads (Java 21)

Used for parallel API execution:

* Eliminates platform thread blocking
* Enables lightweight concurrency for I/O-heavy API calls

👉 Chosen over traditional thread pools for:

* Better scalability
* Reduced resource overhead

---

### 4. Config-Driven Design

All environment behavior is externalized:

* YAML-based configuration
* Supports environment + region overrides

👉 Enables:

* Zero code changes across environments
* Easy onboarding for new services

---

## 📈 Scalability & Performance

This framework is designed for **high-scale execution**:

* Supports parallel execution using TestNG + Virtual Threads
* Handles large test matrices across multiple dimensions
* Optimized for I/O-heavy API workloads

### Example:

* Execute 50+ API requests concurrently using virtual threads
* Run regression across multiple regions in parallel

---

## 🔄 CI/CD Strategy

Designed to integrate seamlessly with modern pipelines:

### Pipeline Stages:

* **PR Validation** → Smoke tests (fast feedback)
* **Nightly Runs** → Full regression suite
* **Release Validation** → Multi-dimensional execution

### Features:

* Fail-fast validation
* Retry for flaky tests
* Environment-specific pipelines

---

## 🧩 Extensibility

The framework is designed as a **platform**, not just a test suite.

### Easily extendable for:

* New domains/services
* New authentication mechanisms
* Additional regions or environments
* Custom validation layers

---

## 🌍 Real-World Use Case

This platform is ideal for:

* Fintech systems with region-specific APIs
* E-commerce platforms with global users
* SaaS platforms with multi-tenant architecture

Example:

> Validate APIs across US, EU, and APAC regions with different authentication and user roles in a single execution.

---

## ⚡ Java 21 Virtual Threads

```java
List<ApiResponse> responses = vtClient.executeParallel(requests);
```

* Executes concurrent API calls efficiently
* Reduces blocking compared to traditional threads

---

## 🧪 Writing Tests

```java
ApiResponse response = apiClient.get(request);

ResponseValidator.of(response)
        .statusCode(200)
        .responseTimeLessThan(2000)
        .validateAll();
```

---

## ⚙️ Configuration

* YAML-based environment configuration
* Supports per-region and per-auth overrides

---

## 📊 Reporting

* **Allure Reports** → Rich execution insights
* **Extent Reports** → Parallel execution dashboards

---

## 🔄 Retry Strategy

* Test-level retry for flaky tests
* Request-level retry for transient failures

---

## 🎯 Key Highlights

* Multi-dimensional testing model
* Java 21 virtual thread concurrency
* Pluggable authentication strategies
* CI/CD-ready design
* Scalable for distributed systems

---

## 🚀 Getting Started

```bash
mvn test -Pdev-us
```

---

## 👨‍💻 Author

Built as part of a **scalable test architecture initiative** focused on modern distributed systems.

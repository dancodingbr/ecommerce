# E-commerce Platform

This document provides a comprehensive overview of the E-commerce platform, its architecture, and instructions for building, running, and developing for it.

## Project Overview

This is a microservices-based e-commerce platform built primarily with Java and Spring Boot. The platform is designed to be a modern, scalable, and resilient online shopping solution.

### Architecture

The platform follows a microservices architecture, with each service responsible for a specific business domain. The services are containerized using Docker and orchestrated with Docker Compose.

The key components of the architecture are:

*   **API Gateway:** The single entry point for all client requests. It is responsible for routing, security, and cross-cutting concerns.
*   **Service Registry:** A central registry where all services register themselves and discover other services.
*   **Authentication Service:** Manages user authentication and authorization using Keycloak.
*   **Product Service:** Manages the product catalog, using MongoDB for storage.
*   **Cart Service:** Manages shopping carts, using Redis for fast access to cart data.
*   **Order Service:** Manages orders and transactions, using PostgreSQL for data consistency.
*   **Notification Service:** Sends notifications to users, using RabbitMQ for asynchronous messaging.
*   **Frontend:** A modern single-page application built with Angular that provides the user interface.

### Technologies

*   **Backend:** Java, Spring Boot, Spring Cloud
*   **Frontend:** Angular, TypeScript
*   **Databases:** PostgreSQL, MongoDB, Redis
*   **Messaging:** RabbitMQ
*   **Authentication:** Keycloak
*   **Containerization:** Docker, Docker Compose
*   **Build Tool:** Maven

## Building and Running

The entire platform can be built and run using Docker Compose.

### Prerequisites

*   Docker
*   Docker Compose

### Instructions

1.  **Clone the repository:**

    ```bash
    git clone https://github.com/your-username/ecommerce.git
    cd ecommerce
    ```

2.  **Build and run the services:**

    ```bash
    docker-compose up -d --build
    ```

    This will build the Docker images for all services and start the containers.

3.  **Access the application:**

    *   **Frontend:** [http://localhost:8087](http://localhost:8087)
    *   **API Gateway:** [http://localhost:8080](http://localhost:8080)
    *   **Service Registry:** [http://localhost:8761](http://localhost:8761)
    *   **Keycloak Admin Console:** [http://localhost:8082](http://localhost:8082)
    *   **Auth Service:** [http://localhost:8081](http://localhost:8081)
    *   **Product Service:** [http://localhost:8083](http://localhost:8083)
    *   **Cart Service:** [http://localhost:8084](http://localhost:8084)
    *   **Order Service:** [http://localhost:8085](http://localhost:8085)
    *   **Notification Service:** [http://localhost:8086](http://localhost:8086)
    *   **Redis Insight:** [http://localhost:5540](http://localhost:5540)
    *   **pgAdmin:** [http://localhost:5050](http://localhost:5050)
    *   **RabbitMQ Management:** [http://localhost:15672](http://localhost:15672)
    *   **MailHog:** [http://localhost:8025](http://localhost:8025)

### Running Tests

*   **Backend:** Each service has its own set of unit and integration tests that can be run with Maven.

    ```bash
    ./mvnw test
    ```

*   **Frontend:** The frontend application has unit tests that can be run with `ng test`.

    ```bash
    cd frontend
    npm test
    ```

## Development Conventions

### Code Style

*   **Backend:** The backend services follow the standard Java and Spring Boot conventions.
*   **Frontend:** The frontend application follows the standard Angular and TypeScript conventions.

### Testing

*   All new features should be accompanied by unit and integration tests.
*   Tests should be written in a clear and concise manner.

### Git Workflow

*   Follow the a feature-branch workflow.
*   Create a new branch for each new feature or bug fix.
*   Once the feature is complete, create a pull request to merge it into the main branch.

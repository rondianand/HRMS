**🏢 Internal Enterprise Management Platform**

    A scalable microservices-based internal enterprise management system designed to handle projects, employees, tasks, attendance, documents, notifications, and internal workflows.
    This platform is built using Spring Boot Microservices Architecture with secure REST APIs, service discovery, inter-service communication, and modular design, making it suitable for production-level enterprise environments.

**🚀 Key Features**

    ✔ Microservices Architecture
    
    ✔ Secure REST APIs with Spring Security
    
    ✔ Project lifecycle management
    
    ✔ Employee & role management
    
    ✔ Document upload and storage
    
    ✔ Inter-service communication using Feign
    
    ✔ Notification system for events
    
    ✔ Modular and scalable architecture


**🏗️ System Architecture**

The platform follows a distributed microservices architecture.

                                                      ┌──────────────┐
                                                      │    Client    │
                                                      │ (Web/Mobile) │
                                                      └──────┬───────┘
                                                             │
                                                             ▼
                                                      ┌──────────────┐
                                                      │  API Gateway │
                                                      └──────┬───────┘
                                                             │
                                              ┌──────────────┼──────────────┐
                                              ▼              ▼              ▼
                                       ┌────────────┐ ┌────────────┐ ┌──────────── ┐
                                       │ User       │ │ Project    │ │ Notification│
                                       │ Service    │ │ Service    │ │ Service     │
                                       └────────────┘ └────────────┘ └──────────── ┘
                                              │              │              │
                                              ▼              ▼              ▼
                                       ┌────────────┐ ┌────────────┐ ┌────────────┐
                                       │ Attendance │ │ Task       │ │ Document   │
                                       │ Service    │ │ Service    │ │ Service    │
                                       └────────────┘ └────────────┘ └────────────┘
                                              │
                                              ▼
                                       ┌────────────┐
                                       │ Leave      │
                                       │ Service    │
                                       └────────────┘
 
**🔧 Core Infrastructure Services**
        Service	                Purpose
        
        Eureka Server	        Service discovery
        
        API Gateway	            Central routing and security
        
        Config Server	        Centralized configuration
        
        Feign Client	        Inter-service communication
        
        MySQL	                Database


**🧰 Technology Stack**

  Backend:
  
    Java 17
    
    Spring Boot
    
    Spring Security
    
    Spring Data JPA
    
    Hibernate
    
    Microservices
    
    Spring Cloud
    
    Eureka Service Discovery
    
    OpenFeign
    
    API Gateway
  
  Database
  
    MySQL
    
  Build Tool
  
    Maven
    
  
  Documentation
  
    Swagger / OpenAPI
    
    
**📦 Microservices Modules**

**1️⃣ User Service**

    Handles employee and role management.
    Features:
      Employee registration
      
      Role management
      
      Project manager identification
      
      Employee profile data
  
**2️⃣ Project Service**

    Responsible for managing project lifecycle.
    
    Features:
    
      Create project
      
      Assign project manager
      
      Update project details
      
      Upload project documents
      
      Soft delete projects
      
      Retrieve projects assigned to project manager
      
      Example API:
      
      GET /projects/manager
      
      Returns projects assigned to the logged-in project manager.
  
**3️⃣ Notification Service**

    Handles event-based notifications.
    
    Events include:
    
      Project assignment
      
      Project updates
      
      Project deletion
      
      Communication handled using Feign Client.
  
**4️⃣ Attendance Service**

    Tracks employee attendance records.
    
    Features:
    
      Daily attendance logging
      
      Attendance reports
  
**5️⃣ Leave Management Service**

    Manages employee leave requests.
    
      Features:
      
          Apply for leave
          
          Leave approval process
          
          Leave balance tracking
  
**6️⃣ Task Management Service**

    Handles project tasks.
    
    Features:
    
      Task creation
      
      Task assignment
      
      Task tracking
  
**7️⃣ Document Service**

    Handles file storage and document metadata.
    
    Supports:
    
      Project document uploads
      
      File metadata storage
      
      File retrieval
  
**8️⃣ Event Service**

    Manages internal company events.
    
    Examples:
    
      Meetings
      
      Company announcements
      
      Internal activities
  
**9️⃣ Support Ticket Service**

    Internal issue tracking system.
    
    Features:
    
      Ticket creation
      
      Ticket assignment
      
      Issue resolution tracking
  
**🔟 Performance Service**

    Tracks employee work performance.
    
    Features:
    
      Work metrics
      
      Performance evaluation
      
      Productivity tracking
  
**🔐 Security Architecture**

    Authentication and authorization are handled using:
    
    Spring Security
    
    JWT Token Authentication
    
    Flow:
    
            Client Request
                 │
                 ▼
            API Gateway
                 │
                 ▼
            JWT Authentication Filter
                 │
                 ▼
            Microservices

            
    User information is extracted using:
    
    SecurityContextHolder.getContext().getAuthentication()

    
**📂 Project Service Flow**

    Create Project
    
    POST /projects

**Workflow:**

    Authenticated user creates project
    
    Project saved to database
    
    Unique project code generated

    Example:
    
      PROJ0000001
      
      Documents uploaded and stored
      
      Notification sent to project manager
      
**📄 API Example**

    Get Projects Assigned to Logged-in Project Manager
    
    GET /projects/manager

    Response Example:
    
        [
          {
            "projectCode": "PROJ0000005",
            "name": "Internal HR Portal",
            "description": "HR system development",
            "status": "IN_PROGRESS",
            "priority": "HIGH",
            "budget": 25000,
            "currency": "USD"
          }
        ]

    Projects are returned sorted by latest created date.

**📁 Document Upload System**

    Each project can contain multiple documents.
    
    Stored metadata includes:
    
      File name
      
      File type
      
      File size
      
      Upload timestamp
      
      Uploaded user
      
      File path
      
      Files are stored using a file storage service.
  
**🔔 Notification Integration**

    Whenever a project action occurs:
    
      Project created
      
      Project updated
      
      Project deleted
  
    A notification is generated using:
    
      NotificationClient (Feign)
  
**⚙️ Running the Project**

  1️⃣ Clone Repository
  
      git clone https://github.com/your-username/project-name.git
      
  2️⃣ Build the Project
  
      mvn clean install
      
  3️⃣ Start Services
  
    Run services in the following order:
    
        1. Config Server
        
        2. Eureka Server
        
        3. API Gateway
        
        4. Microservices
        
    4️⃣ Access APIs

    Example endpoint:
    
    http://localhost:8080/projects/manager
    
**📊 Database Example**

    Projects table example:
    
    id	      project_code	        name	       project_manager_id
    1	      PROJ0000001	      HR System	            EMP001
    2	      PROJ0000002	      Inventory	            EMP002

**📈 Future Enhancements**

    Planned improvements include:
    
      Docker containerization
      
      Kubernetes deployment
      
      CI/CD pipeline
      
      Advanced role-based access control
      
      Real-time notifications (WebSocket)
      
      Analytics dashboards
      
      Audit logging
  
**🧑‍💻 Developers**

      Chandrabose Pallikanti
      
      Anand Rondi
      
      Vijay Kulakarni
      
      Sushil Lugade
  
**Backend Developers specializing in:**

      Java
      
      Spring Boot
      
      Microservices Architecture
      
      REST API Development
      
      Enterprise Backend Systems
  
**⭐ Contribution**

    Contributions are welcome.
    
    Please open an issue or submit a pull request.

    2026 all rights reserved by thrikaalverse privite limited

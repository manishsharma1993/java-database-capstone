This Spring Boot application uses both MVC and REST controllers. Thymeleaf templates are used for the Admin and Doctor dashboards, while REST APIs serve all other modules. The application interacts with two databases—MySQL (for patient, doctor, appointment, and admin data) and MongoDB (for prescriptions). All controllers route requests through a common service layer, which in turn delegates to the appropriate repositories. MySQL uses JPA entities while MongoDB uses document models.


1. User accesses AdminDashboard or Appointment pages.
2. The action is routed to the appropriate Thymeleaf or REST controller.
3. The controller calls the service layer...
4. Service layer communicates with the Repository Layer to perform data access operations > MySQL repositories which uses spring DATA JPA and MongoDB repository which uses Spring Data MongoDB to manage document based records.
5. After receiving the data from Database, data is converted into JPA entities for SQL operations and documents objects from MongoDB.
6. Model binging takes places where the SQL result and documents are sent back to application via JPA objects and Monogo objects.
7. Finally the MVC flows, models are passed from the controller to Thymeleaf templates and Rest flows into serialization JSON objects as erp HTTP request. 

-- ============================================================================
-- DevScope — V2 Seed Canonical Skill Taxonomy (9 Categories)
-- ============================================================================

INSERT IGNORE INTO skills (name, slug, category, description) VALUES
-- 1. Programming Languages
('Java', 'java', 'PROGRAMMING_LANGUAGES', 'Object-oriented JVM programming language'),
('Python', 'python', 'PROGRAMMING_LANGUAGES', 'General-purpose language for backend, AI, and scripting'),
('JavaScript', 'javascript', 'PROGRAMMING_LANGUAGES', 'Core language of the modern web'),
('TypeScript', 'typescript', 'PROGRAMMING_LANGUAGES', 'Statically typed superset of JavaScript'),
('C++', 'cpp', 'PROGRAMMING_LANGUAGES', 'High-performance systems and competitive programming language'),
('Go', 'go', 'PROGRAMMING_LANGUAGES', 'Compiled language for cloud-native backend services'),
('SQL', 'sql', 'PROGRAMMING_LANGUAGES', 'Structured Query Language for relational databases'),

-- 2. Frontend Development
('React', 'react', 'FRONTEND_DEVELOPMENT', 'Component-based UI library'),
('Next.js', 'nextjs', 'FRONTEND_DEVELOPMENT', 'React meta-framework with SSR/SSG'),
('Tailwind CSS', 'tailwind-css', 'FRONTEND_DEVELOPMENT', 'Utility-first CSS framework'),
('HTML & CSS', 'html-css', 'FRONTEND_DEVELOPMENT', 'Semantic markup and responsive styling'),
('State Management', 'state-management', 'FRONTEND_DEVELOPMENT', 'Redux, Zustand, Context API patterns'),

-- 3. Backend Development
('Spring Boot', 'spring-boot', 'BACKEND_DEVELOPMENT', 'Production Java backend application framework'),
('Spring Security', 'spring-security', 'BACKEND_DEVELOPMENT', 'Authentication, authorization, OAuth2, JWT in Spring'),
('Node.js', 'nodejs', 'BACKEND_DEVELOPMENT', 'JavaScript runtime for backend services'),
('Express.js', 'expressjs', 'BACKEND_DEVELOPMENT', 'Minimal Node.js web framework'),
('FastAPI', 'fastapi', 'BACKEND_DEVELOPMENT', 'Modern async Python API framework'),
('REST API Design', 'rest-api-design', 'BACKEND_DEVELOPMENT', 'Resource modeling, status codes, pagination, OpenAPI'),
('GraphQL', 'graphql', 'BACKEND_DEVELOPMENT', 'Schema-driven API query language'),

-- 4. Database Management
('MySQL', 'mysql', 'DATABASE_MANAGEMENT', 'Relational database management system'),
('PostgreSQL', 'postgresql', 'DATABASE_MANAGEMENT', 'Advanced open-source relational database'),
('MongoDB', 'mongodb', 'DATABASE_MANAGEMENT', 'Document-oriented NoSQL database'),
('Redis', 'redis', 'DATABASE_MANAGEMENT', 'In-memory key-value cache and message broker'),
('JPA & Hibernate', 'jpa-hibernate', 'DATABASE_MANAGEMENT', 'Java ORM and persistence layer'),
('Database Indexing & Tuning', 'database-indexing', 'DATABASE_MANAGEMENT', 'Query plans, normalization, and optimization'),

-- 5. Data Structures & Algorithms
('Arrays & Strings', 'arrays-strings', 'DSA', 'Linear data structures and manipulation techniques'),
('Trees & Graphs', 'trees-graphs', 'DSA', 'BFS, DFS, shortest paths, spanning trees'),
('Dynamic Programming', 'dynamic-programming', 'DSA', 'Memoization, tabulation, state transitions'),
('Greedy & Backtracking', 'greedy-backtracking', 'DSA', 'Optimization and constraint search algorithms'),
('Sorting & Searching', 'sorting-searching', 'DSA', 'Binary search, divide-and-conquer patterns'),

-- 6. Software Engineering
('Git & Version Control', 'git', 'SOFTWARE_ENGINEERING', 'Branching, PR workflows, code reviews'),
('OOP & Design Patterns', 'oop-design-patterns', 'SOFTWARE_ENGINEERING', 'SOLID principles and reusable architecture patterns'),
('Clean Code & Refactoring', 'clean-code', 'SOFTWARE_ENGINEERING', 'Maintainability, readability, and modularity'),
('CI/CD Pipelines', 'cicd', 'SOFTWARE_ENGINEERING', 'Automated build, test, and deployment pipelines'),

-- 7. Cloud & DevOps
('Docker', 'docker', 'CLOUD_DEVOPS', 'Containerization and multi-stage builds'),
('Kubernetes', 'kubernetes', 'CLOUD_DEVOPS', 'Container orchestration and scaling'),
('AWS', 'aws', 'CLOUD_DEVOPS', 'Amazon Web Services cloud infrastructure'),
('Linux Administration', 'linux', 'CLOUD_DEVOPS', 'Shell scripting, processes, networking'),

-- 8. Testing
('JUnit & Mockito', 'junit-mockito', 'TESTING', 'Java unit testing and mocking'),
('Pytest', 'pytest', 'TESTING', 'Python unit and API testing framework'),
('React Testing Library', 'react-testing-library', 'TESTING', 'Component and interaction testing'),
('API Integration Testing', 'api-integration-testing', 'TESTING', 'End-to-end REST contract verification'),

-- 9. System Design
('Microservices Architecture', 'microservices', 'SYSTEM_DESIGN', 'Service boundaries, API gateways, resilience'),
('Caching Strategies', 'caching', 'SYSTEM_DESIGN', 'Read/write-through, eviction, invalidation'),
('Message Queues & Events', 'message-queues', 'SYSTEM_DESIGN', 'Kafka, RabbitMQ, async event-driven systems'),
('Scalability & Load Balancing', 'scalability', 'SYSTEM_DESIGN', 'Horizontal scaling, rate limiting, partitioning');

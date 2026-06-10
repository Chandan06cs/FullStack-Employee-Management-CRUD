-- Create database if it does not exist
CREATE DATABASE IF NOT EXISTS employee_management;

-- Select database
USE employee_management;

-- Create employees table if it does not exist
CREATE TABLE IF NOT EXISTS employees (
    id INT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    department VARCHAR(100) NOT NULL,
    salary DOUBLE NOT NULL
);

-- Show success description
SELECT 'Database and table initialization completed successfully.' AS status;

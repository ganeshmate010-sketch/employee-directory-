-- OS3 Infotech Employee Directory - MySQL 8+ Database Setup & Sample Data
-- This script is repeatable and safe to run multiple times.

CREATE DATABASE IF NOT EXISTS employee_directory
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE employee_directory;

CREATE TABLE IF NOT EXISTS departments (
  id BIGINT NOT NULL AUTO_INCREMENT,
  department_name VARCHAR(80) NOT NULL,
  description VARCHAR(255),
  PRIMARY KEY (id),
  UNIQUE KEY uk_department_name (department_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS employees (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL,
  job_title VARCHAR(100) NOT NULL,
  department_id BIGINT NOT NULL,
  joining_date DATE NOT NULL,
  active_status BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_employee_email (email),
  KEY idx_employee_department (department_id),
  KEY idx_employee_name (name),
  KEY idx_employee_active_status (active_status),
  CONSTRAINT fk_employee_department FOREIGN KEY (department_id)
    REFERENCES departments(id)
    ON DELETE RESTRICT
    ON UPDATE CASCADE
) ENGINE=InnoDB;

INSERT IGNORE INTO departments (department_name, description) VALUES
('Human Resources', 'People operations, talent acquisition, and culture'),
('Engineering', 'Software development, architecture, and platform reliability'),
('Finance', 'Accounting, payroll, and financial planning'),
('Marketing', 'Brand strategy, digital campaigns, and communications'),
('Sales', 'Business development, enterprise accounts, and partnerships'),
('Operations', 'Business operations, IT support, and administration');

INSERT IGNORE INTO employees
(name, email, job_title, department_id, joining_date, active_status) VALUES
('Aarav Sharma', 'aarav.sharma@example.com', 'Java Developer',
  (SELECT id FROM departments WHERE department_name = 'Engineering'), '2024-06-10', TRUE),
('Priya Patel', 'priya.patel@example.com', 'HR Executive',
  (SELECT id FROM departments WHERE department_name = 'Human Resources'), '2023-11-15', TRUE),
('Rohan Deshmukh', 'rohan.deshmukh@example.com', 'Financial Analyst',
  (SELECT id FROM departments WHERE department_name = 'Finance'), '2022-08-01', TRUE),
('Neha Kulkarni', 'neha.kulkarni@example.com', 'Marketing Associate',
  (SELECT id FROM departments WHERE department_name = 'Marketing'), '2025-01-20', FALSE),
('Aditya Joshi', 'aditya.joshi@example.com', 'Sales Executive',
  (SELECT id FROM departments WHERE department_name = 'Sales'), '2024-03-04', TRUE),
('Sneha Nair', 'sneha.nair@example.com', 'Senior QA Engineer',
  (SELECT id FROM departments WHERE department_name = 'Engineering'), '2023-05-18', TRUE),
('Vikram Mehta', 'vikram.mehta@example.com', 'Operations Manager',
  (SELECT id FROM departments WHERE department_name = 'Operations'), '2021-09-12', TRUE),
('Kavya Iyer', 'kavya.iyer@example.com', 'Full Stack Developer',
  (SELECT id FROM departments WHERE department_name = 'Engineering'), '2025-02-03', TRUE),
('Siddharth Verma', 'siddharth.verma@example.com', 'Talent Acquisition Lead',
  (SELECT id FROM departments WHERE department_name = 'Human Resources'), '2022-04-25', TRUE),
('Ananya Rao', 'ananya.rao@example.com', 'Growth Marketing Specialist',
  (SELECT id FROM departments WHERE department_name = 'Marketing'), '2024-07-29', TRUE),
('Karan Malhotra', 'karan.malhotra@example.com', 'Account Executive',
  (SELECT id FROM departments WHERE department_name = 'Sales'), '2023-01-09', FALSE),
('Meera Nair', 'meera.nair@example.com', 'Payroll Specialist',
  (SELECT id FROM departments WHERE department_name = 'Finance'), '2024-10-14', TRUE);

-- Insert admin user (password= password, hashed with BCrypt)
INSERT INTO dbo.USERS (username, password, balance) 
VALUES ('admin', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 1000)
ON CONFLICT (username) DO NOTHING;
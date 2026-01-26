-- Dummy data for notice pagination examples (30 rows)
-- node_business_id is NULL, no notice_role_permission rows.

INSERT INTO notice
  (title, content, start_date, end_date, node_business_id, is_active, reg_id, reg_dtm, upd_id, upd_dtm)
VALUES
  ('Notice 001', 'Dummy notice content 001', '2025-01-01', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 002', 'Dummy notice content 002', '2025-01-02', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 003', 'Dummy notice content 003', '2025-01-03', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 004', 'Dummy notice content 004', '2025-01-04', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 005', 'Dummy notice content 005', '2025-01-05', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 006', 'Dummy notice content 006', '2025-01-06', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 007', 'Dummy notice content 007', '2025-01-07', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 008', 'Dummy notice content 008', '2025-01-08', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 009', 'Dummy notice content 009', '2025-01-09', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 010', 'Dummy notice content 010', '2025-01-10', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 011', 'Dummy notice content 011', '2025-01-11', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 012', 'Dummy notice content 012', '2025-01-12', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 013', 'Dummy notice content 013', '2025-01-13', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 014', 'Dummy notice content 014', '2025-01-14', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 015', 'Dummy notice content 015', '2025-01-15', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 016', 'Dummy notice content 016', '2025-01-16', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 017', 'Dummy notice content 017', '2025-01-17', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 018', 'Dummy notice content 018', '2025-01-18', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 019', 'Dummy notice content 019', '2025-01-19', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 020', 'Dummy notice content 020', '2025-01-20', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 021', 'Dummy notice content 021', '2025-01-21', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 022', 'Dummy notice content 022', '2025-01-22', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 023', 'Dummy notice content 023', '2025-01-23', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 024', 'Dummy notice content 024', '2025-01-24', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 025', 'Dummy notice content 025', '2025-01-25', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 026', 'Dummy notice content 026', '2025-01-26', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 027', 'Dummy notice content 027', '2025-01-27', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 028', 'Dummy notice content 028', '2025-01-28', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 029', 'Dummy notice content 029', '2025-01-29', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL),
  ('Notice 030', 'Dummy notice content 030', '2025-01-30', '2025-12-31', NULL, 1, 'SYSTEM', NOW(), NULL, NULL);

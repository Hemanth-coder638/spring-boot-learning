CREATE TABLE IF NOT EXISTS books(
 id BIGSERIAL PRIMARY KEY,
 title VARCHAR(255) NOT NULL,
 author VARCHAR(255) NOT NULL,
 price NUMERIC(10,2) NOT NULL CHECK(price>0),
 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);



-- preventing duplicate titles,ignoring uppercase/lowercase differences.
CREATE UNIQUE INDEX IF NOT EXISTS uk_books_title ON books(LOWER(title));

--A book can have only one active borrowing record.
CREATE UNIQUE INDEX IF NOT EXISTS
uk_borrow_records_active_book ON borrow_records(book_id) WHERE returned_at IS NULL;

ALTER TABLE books
ADD COLUMN IF NOT EXISTS available BOOLEAN NOT NULL DEFAULT TRUE;

INSERT INTO books (title, author, price) VALUES
('Train to Pakistan', 'Khushwant Singh', 350.00),
('Malgudi Days', 'R. K. Narayan', 299.50),
('Midnight''s Children', 'Salman Rushdie', 599.00),
('A Suitable Boy', 'Vikram Seth', 899.00),
('The White Tiger', 'Aravind Adiga', 450.00),
('Gitanjali', 'Rabindranath Tagore', 249.00),
('Wings of Fire', 'A. P. J. Abdul Kalam', 325.00),
('The Palace of Illusions', 'Chitra Banerjee Divakaruni', 420.00),
('Five Point Someone', 'Chetan Bhagat', 275.00),
('The Immortals of Meluha', 'Amish Tripathi', 399.00),
('Interpreter of Maladies', 'Jhumpa Lahiri', 375.00),
('Clear Light of Day', 'Anita Desai', 360.00),
('Chokher Bali', 'Rabindranath Tagore', 280.00),
('The Guide', 'R. K. Narayan', 310.00)
ON CONFLICT (LOWER(title)) DO NOTHING;

CREATE TABLE IF NOT EXISTS borrow_records(
id BIGSERIAL PRIMARY KEY,
book_id BIGINT NOT NULL,
user_id BIGINT NOT NULL,
borrowed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
returned_at TIMESTAMP,
CONSTRAINT fk_borrow_records_book
FOREIGN KEY (book_id) REFERENCES books(id)
ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_borrow_records_book_user ON borrow_records(book_id,user_id);
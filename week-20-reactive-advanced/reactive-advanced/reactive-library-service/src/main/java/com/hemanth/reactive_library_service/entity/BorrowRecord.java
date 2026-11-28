package com.hemanth.reactive_library_service.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("borrow_records")
public class BorrowRecord {
    @Id
    private Long id;

    @Column("book_id")
    private Long bookId;

    @Column("user_id")
    private Long userId;

    @Column("borrowed_at")
    private LocalDateTime borrowedAt;

    @Column("returned_at")
    private LocalDateTime returnedAt;

}

package com.hemanth.reactive_library_service.repository;

import com.hemanth.reactive_library_service.entity.BorrowRecord;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface BorrowRecordRepository extends ReactiveCrudRepository<BorrowRecord,Long> {
    //Finding an active borrowing record for a particular book and user
    @Query("""
            SELECT FROM borrow_records
            WHERE book_id = :bookId
            AND user_id = :userId
            ORDER BY borrowed_at DESC
            LIMIT 1
            """)
    Mono<BorrowRecord> findOpenBorrowRecord(@Param("bookId") Long bookId
            ,@Param("userId") Long userId);

}

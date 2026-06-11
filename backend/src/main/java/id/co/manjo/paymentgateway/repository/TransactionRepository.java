package id.co.manjo.paymentgateway.repository;

import id.co.manjo.paymentgateway.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository
        extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByReferenceNumber(String referenceNumber);

    boolean existsByPartnerReferenceNumber(String partnerReferenceNumber);

    /** Pulls the next value from the DB sequence used to mint reference numbers. */
    @Query(value = "SELECT nextval('reference_number_seq')", nativeQuery = true)
    long nextReferenceSequence();
}

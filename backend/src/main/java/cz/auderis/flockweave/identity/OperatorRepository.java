package cz.auderis.flockweave.identity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Storage for the singleton local operator. */
public interface OperatorRepository extends JpaRepository<OperatorAccount, Integer> {
    /** Allows only the first setup session to complete the change. */
    @Modifying
    @Query("update OperatorAccount a set a.passwordHash = ?1, a.temporary = false where a.id = 1 and a.temporary = true")
    int replaceTemporary(String hash);
}

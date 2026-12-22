package cz.auderis.flockweave.identity;

import org.springframework.data.jpa.repository.JpaRepository;

/** Storage for the singleton local operator. */
public interface OperatorRepository extends JpaRepository<OperatorAccount, Integer> {
}

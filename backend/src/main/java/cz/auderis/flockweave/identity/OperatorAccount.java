package cz.auderis.flockweave.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.domain.Persistable;

/** The one local operator account. */
@Entity
@Table(name = "operator_account")
public class OperatorAccount implements Persistable<Integer> {
    @Id
    private Integer id;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    /** For Hibernate. */
    protected OperatorAccount() {
    }

    OperatorAccount(String passwordHash) {
        this.id = 1;
        this.passwordHash = passwordHash;
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return true;
    }

    /** Returns the encoded password. */
    public String passwordHash() {
        return passwordHash;
    }
}

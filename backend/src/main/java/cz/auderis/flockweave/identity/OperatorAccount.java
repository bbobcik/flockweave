package cz.auderis.flockweave.identity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

/** The one local operator account. */
@Entity
@Table(name = "operator_account")
public class OperatorAccount implements Persistable<Integer> {
    @Id
    private Integer id;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "temporary_password", nullable = false)
    private boolean temporary;

    @Transient
    private boolean newAccount = true;

    /** For Hibernate. */
    protected OperatorAccount() {
    }

    OperatorAccount(String passwordHash, boolean temporary) {
        this.id = 1;
        this.passwordHash = passwordHash;
        this.temporary = temporary;
    }

    /** Whether the operator must replace a generated password. */
    public boolean temporary() {
        return temporary;
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return newAccount;
    }

    @PostLoad
    @PostPersist
    void markStored() {
        newAccount = false;
    }

    /** Returns the encoded password. */
    public String passwordHash() {
        return passwordHash;
    }
}

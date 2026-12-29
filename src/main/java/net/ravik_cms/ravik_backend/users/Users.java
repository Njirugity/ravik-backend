package net.ravik_cms.ravik_backend.users;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import net.ravik_cms.ravik_backend.common.baseEntities.BaseEntity;
import net.ravik_cms.ravik_backend.dailyLog.DailyLog;

import org.hibernate.annotations.ColumnDefault;

import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Users extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(unique = true)
    private String userName;
    @Column(unique = true)
    private String email;
    private String password;
    private String phoneNumber;
    private String idNumber;
    @ManyToOne
    private DailyLog dailyLog;
    /**
     * True only for self-registered users who haven't confirmed their email yet; login is refused
     * while set. Staff and accounts that predate verification keep the default and aren't blocked.
     */
    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean emailVerificationPending = false;
}

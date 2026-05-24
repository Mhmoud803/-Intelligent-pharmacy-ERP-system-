package com.erp.financial.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "gl_account")
public class GlAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_code", nullable = false, unique = true)
    private String accountCode;

    @Column(name = "account_name", nullable = false)
    private String accountName;

    @Column(name = "account_category", nullable = false)
    private String accountCategory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_account_id")
    private GlAccount parentAccount;

    @Column(name = "allow_posting", nullable = false)
    private boolean allowPosting = true;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "system_generated", nullable = false)
    private boolean systemGenerated;
}

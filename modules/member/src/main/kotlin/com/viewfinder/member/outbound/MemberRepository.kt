package com.viewfinder.member.outbound

import com.viewfinder.member.domain.Member
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

internal interface MemberRepository : JpaRepository<Member, UUID>

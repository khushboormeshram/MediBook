package com.medibook.repository;
import com.medibook.entity.DoctorProfile; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import jakarta.persistence.LockModeType; import java.util.*;
public interface DoctorProfileRepository extends JpaRepository<DoctorProfile,Long>{
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select d from DoctorProfile d where d.userId=:id") Optional<DoctorProfile> lockById(@Param("id") Long id);
 @Query("select d from DoctorProfile d where d.verified=true and d.user.active=true and (:specialty is null or lower(d.specialty.name)=lower(cast(:specialty as string))) and (:location is null or lower(d.location) like lower(concat('%',cast(:location as string),'%'))) and (:maxFee is null or d.consultationFee<=cast(:maxFee as bigdecimal))") List<DoctorProfile> search(@Param("specialty") String specialty,@Param("location") String location,@Param("maxFee") java.math.BigDecimal maxFee);
}

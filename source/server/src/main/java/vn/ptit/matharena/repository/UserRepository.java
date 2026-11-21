package vn.ptit.matharena.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import vn.ptit.matharena.entity.User;
public interface UserRepository extends JpaRepository<User,Long> {
 Optional<User> findByUsername(String username);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select u from User u where u.id=:id")
 Optional<User> findForUpdate(@Param("id") long id);
 boolean existsByUsername(String username);
 boolean existsByEmail(String email);
}

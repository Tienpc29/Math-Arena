package vn.ptit.matharena.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.ptit.matharena.entity.Question;
public interface QuestionRepository extends JpaRepository<Question,Long> {
 List<Question> findByStatus(String status);
}

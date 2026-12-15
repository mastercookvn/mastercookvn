package mastercookvn.mastercookvn.booking;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import mastercookvn.mastercookvn.persistence.EntityRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SurveyAnswerRepository extends EntityRepository<SurveyAnswer> {
	@Query("select answer from SurveyAnswer answer where answer.survey.id in :surveyIds order by answer.sortOrder, answer.id")
	List<SurveyAnswer> findBySurveyIds(@Param("surveyIds") Collection<UUID> surveyIds);
}

package uk.ac.bbsrc.tgac.miso.persistence.impl;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.metamodel.SingularAttribute;
import uk.ac.bbsrc.tgac.miso.core.data.impl.Assay;
import uk.ac.bbsrc.tgac.miso.core.data.impl.AssayMetric;
import uk.ac.bbsrc.tgac.miso.core.data.impl.Assay_;
import uk.ac.bbsrc.tgac.miso.core.data.impl.Requisition;
import uk.ac.bbsrc.tgac.miso.core.data.impl.Requisition_;
import uk.ac.bbsrc.tgac.miso.core.data.impl.UserImpl;
import uk.ac.bbsrc.tgac.miso.core.util.DateType;
import uk.ac.bbsrc.tgac.miso.persistence.AssayDao;

@Transactional(rollbackFor = Exception.class)
@Repository
public class HibernateAssayDao extends HibernateSaveDao<Assay>
    implements AssayDao, JpaCriteriaPaginatedDataSource<Assay, Assay> {

  public HibernateAssayDao() {
    super(Assay.class);
  }

  @Override
  public Assay getByAliasAndVersion(String alias, String version) throws IOException {
    QueryBuilder<Assay, Assay> builder = new QueryBuilder<>(currentSession(), Assay.class, Assay.class);
    builder.addPredicate(builder.getCriteriaBuilder().equal(builder.getRoot().get(Assay_.alias), alias));
    builder.addPredicate(builder.getCriteriaBuilder().equal(builder.getRoot().get(Assay_.version), version));
    return builder.getSingleResultOrNull();
  }

  @Override
  public long getUsage(Assay assay) throws IOException {
    return getUsageInCollection(Requisition.class, Requisition_.ASSAYS, assay);
  }

  @Override
  public List<Assay> listByIdList(Collection<Long> ids) throws IOException {
    return listByIdList(Assay_.ASSAY_ID, ids);
  }

  @Override
  public void deleteAssayMetric(AssayMetric metric) throws IOException {
    currentSession().remove(metric);
  }

  @Override
  public Class<Assay> getEntityClass() {
    return Assay.class;
  }

  @Override
  public Class<Assay> getResultClass() {
    return Assay.class;
  }

  @Override
  public String getFriendlyName() {
    return "Assay";
  }

  @Override
  public SingularAttribute<? super Assay, ?> getIdProperty() {
    return Assay_.assayId;
  }

  @Override
  public Path<?> propertyForDate(QueryBuilder<?, Assay> builder, DateType type) {
    switch (type) {
      case ENTERED:
        return builder.getRoot().get(Assay_.created);
      case UPDATE:
        return builder.getRoot().get(Assay_.lastModified);
      default:
        return null;
    }
  }

  @Override
  public List<Path<String>> getSearchProperties(Root<Assay> root) {
    return List.of(root.get(Assay_.alias), root.get(Assay_.description), root.get(Assay_.version));
  }

  @Override
  public SingularAttribute<? super Assay, ? extends UserImpl> propertyForUser(boolean creator) {
    return creator ? Assay_.creator : Assay_.lastModifier;
  }

  @Override
  public void restrictPaginationByArchived(QueryBuilder<?, Assay> builder, boolean isArchived,
      Consumer<String> errorHandler) {
    builder.addPredicate(builder.getCriteriaBuilder().equal(builder.getRoot().get(Assay_.archived), isArchived));
  }

}

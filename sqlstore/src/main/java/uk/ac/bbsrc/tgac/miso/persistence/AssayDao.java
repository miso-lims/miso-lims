package uk.ac.bbsrc.tgac.miso.persistence;

import java.io.IOException;

import uk.ac.bbsrc.tgac.miso.core.data.impl.Assay;
import uk.ac.bbsrc.tgac.miso.core.data.impl.AssayMetric;
import uk.ac.bbsrc.tgac.miso.core.util.PaginatedDataSource;

public interface AssayDao extends BulkSaveDao<Assay>, PaginatedDataSource<Assay> {

  Assay getByAliasAndVersion(String alias, String version) throws IOException;

  long getUsage(Assay assay) throws IOException;

  void deleteAssayMetric(AssayMetric metric) throws IOException;

}

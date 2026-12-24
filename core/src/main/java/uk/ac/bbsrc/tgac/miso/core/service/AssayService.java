package uk.ac.bbsrc.tgac.miso.core.service;

import uk.ac.bbsrc.tgac.miso.core.data.impl.Assay;
import uk.ac.bbsrc.tgac.miso.core.util.PaginatedDataSource;

public interface AssayService
    extends SaveService<Assay>, DeleterService<Assay>, ListService<Assay>, PaginatedDataSource<Assay> {

}

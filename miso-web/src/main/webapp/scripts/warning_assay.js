WarningTarget.assay = {
  getWarnings: function (assay) {
    return [
      {
        include: assay.draft,
        headerMessage: "Draft assay - not ready for production use",
        tableMessage: "Draft assay",
        level: "important",
      },
    ];
  },
};

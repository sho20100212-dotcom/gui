private String getLocalizedDescription(CarpetRule<?> rule) {
        String name = rule.name();
        String translated = CarpetGuiTranslations.getDescription(name);
        if (translated != null && !translated.isEmpty()) {
            return translated;
        }
        String[] candidateKeys = new String[]{
                "carpet.rule." + name + ".desc",
                "carpettisaddition.rule." + name + ".desc",
                "cca.rule." + name + ".desc",
                "gca.rule." + name + ".desc",
                "igny.rule." + name + ".desc"
        };
        for (String key : candidateKeys) {
            if (I18n.hasTranslation(key)) {
                return I18n.translate(key);
            }
        }
        return name;
    }

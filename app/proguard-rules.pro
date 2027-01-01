# JGit's NLS creates TranslationBundle subclasses and fills their String fields by reflection from the .properties named
# after the class; its only other reflection, Config.getEnum's values(), is covered by the default enum rule
-keep class * extends org.eclipse.jgit.nls.TranslationBundle {
    public <init>();
    public java.lang.String *;
}
# JVM-only APIs JGit references but never uses on Android
-dontwarn java.lang.management.**
-dontwarn javax.management.**
-dontwarn org.ietf.jgss.**
-dontwarn org.slf4j.impl.StaticLoggerBinder

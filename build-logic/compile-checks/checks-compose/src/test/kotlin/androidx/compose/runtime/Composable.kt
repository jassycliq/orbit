package androidx.compose.runtime

/** Stand-in for Compose's annotation so the tests compile without the Compose runtime. */
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.TYPE, AnnotationTarget.TYPE_PARAMETER, AnnotationTarget.PROPERTY_GETTER)
annotation class Composable

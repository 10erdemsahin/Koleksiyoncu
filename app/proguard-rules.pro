# Firestore toObject() ve Gson, model sınıflarını yansıma (reflection) ile doldurur;
# release derlemesinde alan adlarının değişmemesi için bu sınıflar korunur.
-keep class com.koleksiyoncu.app.data.model.** { *; }
-keep class com.koleksiyoncu.app.data.remote.dto.** { *; }
-keepattributes Signature
-keepattributes *Annotation*

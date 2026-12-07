package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AaishaAdminUser
import com.example.data.model.AaishaCategory
import com.example.data.model.AaishaCloudBackup
import com.example.data.model.AaishaConstants
import com.example.data.model.AaishaCustomer
import com.example.data.model.AaishaEmployee
import com.example.data.model.AaishaExpense
import com.example.data.model.AaishaFinanceEntry
import com.example.data.model.AaishaInstallmentContract
import com.example.data.model.AaishaProduct
import com.example.data.model.AaishaReturnRecord
import com.example.data.model.AaishaSaleTransaction
import com.example.data.model.AaishaSupplier
import com.example.data.model.PosCartItem
import com.example.data.model.PurchaseLineItem
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max

class AaishaFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "id_${UUID.randomUUID().toString().take(12)}" }
    }

    private fun newDocId(prefix: String): String =
        "${prefix}-${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private suspend fun <T> executeWithTokenRetry(
        operationType: OperationType,
        path: String,
        permissionDeniedMessage: String = "تعذر الحفظ بسبب نقص الصلاحيات. تحقق من صلاحيات الحساب أو قواعد قاعدة البيانات.",
        block: suspend () -> T
    ): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreEx = generateSequence(e as Throwable) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreEx?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                val currentUser = auth.currentUser
                if (currentUser != null) {
                    try {
                        currentUser.getIdToken(true).await()
                        return Result.success(block())
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (retryError: Exception) {
                        val retryFirestoreEx = generateSequence(retryError as Throwable) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        handleFirestoreError(retryError, operationType, path)
                        val finalError = if (retryFirestoreEx?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                            IllegalStateException(permissionDeniedMessage, retryError)
                        } else {
                            retryError
                        }
                        return Result.failure(finalError)
                    }
                }
            }
            handleFirestoreError(e, operationType, path)
            val finalError = if (firestoreEx?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                IllegalStateException(permissionDeniedMessage, e)
            } else {
                e
            }
            Result.failure(finalError)
        }
    }

    private fun <T> safeCollectionFlow(
        userId: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeProducts(userId: String): Flow<List<AaishaProduct>> =
        safeCollectionFlow(userId, "products", AaishaProduct::class.java)

    fun observeCategories(userId: String): Flow<List<AaishaCategory>> =
        safeCollectionFlow(userId, "categories", AaishaCategory::class.java)

    fun observeCustomers(userId: String): Flow<List<AaishaCustomer>> =
        safeCollectionFlow(userId, "customers", AaishaCustomer::class.java)

    fun observeSuppliers(userId: String): Flow<List<AaishaSupplier>> =
        safeCollectionFlow(userId, "suppliers", AaishaSupplier::class.java)

    fun observeFinanceEntries(userId: String): Flow<List<AaishaFinanceEntry>> =
        safeCollectionFlow(userId, "finance_entries", AaishaFinanceEntry::class.java)

    fun observeSales(userId: String): Flow<List<AaishaSaleTransaction>> =
        safeCollectionFlow(userId, "sales", AaishaSaleTransaction::class.java)

    fun observeCloudBackups(userId: String): Flow<List<AaishaCloudBackup>> =
        safeCollectionFlow(userId, "cloud_backups", AaishaCloudBackup::class.java)

    fun observeEmployees(userId: String): Flow<List<AaishaEmployee>> =
        safeCollectionFlow(userId, "employees", AaishaEmployee::class.java)

    fun observeInstallments(userId: String): Flow<List<AaishaInstallmentContract>> =
        safeCollectionFlow(userId, "installments", AaishaInstallmentContract::class.java)

    fun observeReturns(userId: String): Flow<List<AaishaReturnRecord>> =
        safeCollectionFlow(userId, "returns", AaishaReturnRecord::class.java)

    fun observeExpenses(userId: String): Flow<List<AaishaExpense>> =
        safeCollectionFlow(userId, "expenses", AaishaExpense::class.java)

    fun observeAdminUsers(userId: String): Flow<List<AaishaAdminUser>> =
        safeCollectionFlow(userId, "admin_users", AaishaAdminUser::class.java)

    suspend fun ensureUserWorkspaceSeeded(displayName: String, email: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            val profileSnap = userDoc(uid).get().await()
            if (profileSnap.exists() && (profileSnap.getBoolean("seeded") == true)) {
                return@executeWithTokenRetry Unit
            }

            val batch = db.batch()
            if (!profileSnap.exists()) {
                batch.set(
                    userDoc(uid),
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName.take(100),
                        "email" to email.take(150),
                        "seeded" to true,
                        "autoUpload" to true,
                        "autoDownload" to false,
                        "retentionMode" to "older_than_days",
                        "retentionDays" to 90L,
                        "retentionKeepLast" to 10L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    userDoc(uid),
                    mapOf(
                        "seeded" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Seed starter category + products, customers, and suppliers from AaishaStoreController
            val catGeneral = userDoc(uid).collection("categories").document("cat-general")
            batch.set(
                catGeneral,
                AaishaCategory(
                    name = AaishaConstants.DEFAULT_GROUP_NAME,
                    parentGroupName = AaishaConstants.DEFAULT_GROUP_NAME,
                    description = "الفئة الافتراضية العامة للأصناف",
                    defaultTaxRatePercent = 14.0,
                    sortOrder = 0,
                    active = true
                ).toCreateMap()
            )

            val p1 = userDoc(uid).collection("products").document("p-1")
            batch.set(
                p1,
                AaishaProduct(
                    sku = "50064861",
                    barcodes = listOf("50064861", "6221001001"),
                    name = "فازلين شفاف اصلي",
                    category = AaishaConstants.DEFAULT_GROUP_NAME,
                    categoryId = "cat-general",
                    mainGroup = AaishaConstants.DEFAULT_GROUP_NAME,
                    subGroup = AaishaConstants.DEFAULT_GROUP_NAME,
                    costPrice = 80.0,
                    sellPrice = 100.0,
                    wholesalePrice = 92.0,
                    superWholesalePrice = 88.0,
                    minSellPrice = 85.0,
                    taxRatePercent = 14.0,
                    taxInclusive = false,
                    warehouse = AaishaConstants.SHOP_WAREHOUSE,
                    quantity = 6.0,
                    minQuantity = 2.0
                ).toCreateMap()
            )
            val p2 = userDoc(uid).collection("products").document("p-2")
            batch.set(
                p2,
                AaishaProduct(
                    sku = "50064862",
                    barcodes = listOf("50064862", "6221001002"),
                    name = "فازلين شفاف اصلي",
                    category = AaishaConstants.DEFAULT_GROUP_NAME,
                    categoryId = "cat-general",
                    mainGroup = AaishaConstants.DEFAULT_GROUP_NAME,
                    subGroup = AaishaConstants.DEFAULT_GROUP_NAME,
                    costPrice = 75.0,
                    sellPrice = 100.0,
                    wholesalePrice = 90.0,
                    superWholesalePrice = 85.0,
                    minSellPrice = 82.0,
                    taxRatePercent = 14.0,
                    taxInclusive = false,
                    warehouse = AaishaConstants.MAIN_WAREHOUSE,
                    quantity = 24.0,
                    minQuantity = 5.0
                ).toCreateMap()
            )

            val c1 = userDoc(uid).collection("customers").document("c-1001")
            batch.set(
                c1,
                mapOf(
                    "code" to "1001",
                    "name" to "عائشة محمود",
                    "phone" to "01030550755",
                    "pricingType" to "قطاعي",
                    "openingBalance" to 450.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val c2 = userDoc(uid).collection("customers").document("c-1002")
            batch.set(
                c2,
                mapOf(
                    "code" to "1002",
                    "name" to "محمد زغلول",
                    "phone" to "01030550754",
                    "pricingType" to "جملة",
                    "openingBalance" to 1200.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val s1 = userDoc(uid).collection("suppliers").document("sup-1001")
            batch.set(
                s1,
                mapOf(
                    "code" to "1001",
                    "name" to "مورد داخلي",
                    "phone" to "0",
                    "address" to "",
                    "balance" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val s2 = userDoc(uid).collection("suppliers").document("sup-1002")
            batch.set(
                s2,
                mapOf(
                    "code" to "1002",
                    "name" to "محمود بروتين",
                    "phone" to "",
                    "address" to "",
                    "balance" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
        }
    }

    // ------------------------------------------------------------------------
    // Categories (Main & Sub Inventory Groups)
    // ------------------------------------------------------------------------

    suspend fun saveCategory(category: AaishaCategory, isEdit: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docId = if (isEdit && category.id.isNotBlank()) sanitizeId(category.id) else newDocId("cat")
        val docRef = userDoc(uid).collection("categories").document(docId)
        return executeWithTokenRetry(if (isEdit) OperationType.UPDATE else OperationType.CREATE, docRef.path) {
            require(category.name.trim().isNotEmpty()) { "اسم الفئة مطلوب" }
            if (isEdit) {
                docRef.update(category.toUpdateMap()).await()
            } else {
                docRef.set(category.toCreateMap()).await()
            }
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("categories").document(sanitizeId(categoryId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            val catSnap = docRef.get().await()
            val catName = catSnap.getString("name").orEmpty().trim()
            val productsSnap = userDoc(uid).collection("products").get().await()
            val inUse = productsSnap.documents.any { p ->
                p.getString("categoryId") == categoryId ||
                    (catName.isNotEmpty() && (
                        p.getString("category").equals(catName, ignoreCase = true) ||
                            p.getString("mainGroup").equals(catName, ignoreCase = true) ||
                            p.getString("subGroup").equals(catName, ignoreCase = true)
                        ))
            }
            if (inUse) {
                throw IllegalStateException("لا يمكن الحذف لارتباطه بأصناف أو عمليات مسجلة")
            }
            docRef.delete().await()
        }
    }

    // ------------------------------------------------------------------------
    // Products & Warehouse Transfer
    // ------------------------------------------------------------------------

    suspend fun fetchProducts(userId: String = requireUserId()): Result<List<AaishaProduct>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        if (uid != userId) return Result.failure(IllegalStateException("Signed-in user mismatch"))
        val path = "users/$uid/products"
        return executeWithTokenRetry(OperationType.LIST, path) {
            val snap = userDoc(uid).collection("products").get().await()
            snap.toObjects(
                AaishaProduct::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        }
    }

    suspend fun fetchProductById(
        productId: String,
        userId: String = requireUserId()
    ): Result<AaishaProduct?> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        if (uid != userId) return Result.failure(IllegalStateException("Signed-in user mismatch"))
        val cleanId = productId.trim()
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("معرف الصنف مطلوب"))
        val docRef = userDoc(uid).collection("products").document(sanitizeId(cleanId))
        return executeWithTokenRetry(OperationType.GET, docRef.path) {
            val snap = docRef.get().await()
            if (snap.exists()) {
                snap.toObject(
                    AaishaProduct::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
        }
    }

    suspend fun addProduct(product: AaishaProduct): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docId = if (product.id.isNotBlank()) sanitizeId(product.id) else newDocId("p")
        val docRef = userDoc(uid).collection("products").document(docId)
        return executeWithTokenRetry(OperationType.CREATE, docRef.path) {
            require(product.name.trim().isNotEmpty()) { "اسم الصنف مطلوب" }
            val existingSnap = userDoc(uid).collection("products").get().await()
            val existingSkus = existingSnap.documents.mapNotNull { it.getString("sku") }
            val requestedSku = product.sku.trim().take(64)
            val resolvedSku = if (requestedSku.isNotEmpty() && existingSkus.none { it.equals(requestedSku, ignoreCase = true) }) {
                requestedSku
            } else {
                com.example.data.model.AaishaCodeSequence.nextSequentialCode(existingSkus, 1001)
            }
            val fixedProduct = product.copy(
                sku = resolvedSku,
                barcodes = (listOf(resolvedSku) + product.barcodes).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            )
            docRef.set(fixedProduct.toCreateMap(fallbackSku = resolvedSku)).await()
            docId
        }
    }

    suspend fun updateProduct(product: AaishaProduct): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        if (product.id.isBlank()) return Result.failure(IllegalArgumentException("معرف الصنف مطلوب للتحديث"))
        val docRef = userDoc(uid).collection("products").document(sanitizeId(product.id))
        return executeWithTokenRetry(OperationType.UPDATE, docRef.path) {
            require(product.name.trim().isNotEmpty()) { "اسم الصنف مطلوب" }
            docRef.update(product.toUpdateMap()).await()
        }
    }

    suspend fun saveProduct(product: AaishaProduct, isEdit: Boolean): Result<Unit> {
        return if (isEdit) {
            updateProduct(product)
        } else {
            addProduct(product).map { Unit }
        }
    }

    suspend fun addBarcodeToProduct(product: AaishaProduct, barcode: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val cleanCode = barcode.trim().take(64)
        if (cleanCode.isEmpty()) return Result.failure(IllegalArgumentException("أدخل رقم باركود صحيح"))
        val docRef = userDoc(uid).collection("products").document(sanitizeId(product.id))
        return executeWithTokenRetry(OperationType.UPDATE, docRef.path) {
            val updated = (product.allCodes() + cleanCode).distinct().take(30)
            docRef.update(
                mapOf(
                    "barcodes" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("products").document(sanitizeId(productId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            val prodSnap = docRef.get().await()
            val prodName = prodSnap.getString("name").orEmpty().trim()
            if (prodName.isNotEmpty()) {
                val salesSnap = userDoc(uid).collection("sales").get().await()
                val inSales = salesSnap.documents.any {
                    it.getString("itemsSummary").orEmpty().contains(prodName, ignoreCase = true)
                }
                val finSnap = userDoc(uid).collection("finance_entries").get().await()
                val inFinance = finSnap.documents.any {
                    val kind = it.getString("kind").orEmpty()
                    (kind == "purchase" || kind == "return") &&
                        it.getString("notes").orEmpty().contains(prodName, ignoreCase = true)
                }
                val retSnap = userDoc(uid).collection("returns").get().await()
                val inReturns = retSnap.documents.any {
                    it.getString("itemsSummary").orEmpty().contains(prodName, ignoreCase = true)
                }
                if (inSales || inFinance || inReturns) {
                    throw IllegalStateException("لا يمكن الحذف لارتباطه بعمليات أو أرصدة حسابية مسجلة")
                }
            }
            docRef.delete().await()
        }
    }

    suspend fun transferStock(
        products: List<AaishaProduct>,
        productId: String,
        fromWarehouse: String,
        toWarehouse: String,
        qty: Double
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid/products"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            require(fromWarehouse != toWarehouse) { "اختر مخزنين مختلفين للتحويل" }
            require(qty > 0.0) { "الكمية المحولة يجب أن تكون أكبر من صفر" }
            val src = products.firstOrNull { it.id == productId && it.warehouse == fromWarehouse }
                ?: throw IllegalStateException("الصنف غير موجود في $fromWarehouse")
            check(src.quantity >= qty) { "الكمية المتاحة في $fromWarehouse غير كافية" }

            val dstExisting = products.firstOrNull { it.name == src.name && it.warehouse == toWarehouse }
            val batch = db.batch()
            val srcRef = userDoc(uid).collection("products").document(sanitizeId(src.id))
            batch.update(
                srcRef,
                mapOf(
                    "quantity" to (src.quantity - qty),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (dstExisting != null) {
                val dstRef = userDoc(uid).collection("products").document(sanitizeId(dstExisting.id))
                batch.update(
                    dstRef,
                    mapOf(
                        "quantity" to (dstExisting.quantity + qty),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val suffix = if (toWarehouse == AaishaConstants.SHOP_WAREHOUSE) "S" else "M"
                val newId = sanitizeId("${src.id}_$suffix")
                val dstRef = userDoc(uid).collection("products").document(newId)
                val dstSku = "${src.sku.take(58)}-$suffix"
                val dstBarcodes = (listOf(dstSku) + src.allCodes()).distinct().take(30)
                batch.set(
                    dstRef,
                    src.copy(
                        sku = dstSku,
                        barcodes = dstBarcodes,
                        warehouse = toWarehouse,
                        quantity = qty
                    ).toCreateMap()
                )
            }
            batch.commit().await()
        }
    }

    // ------------------------------------------------------------------------
    // Customers & Payments
    // ------------------------------------------------------------------------

    suspend fun saveCustomer(customer: AaishaCustomer, isEdit: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docId = if (isEdit && customer.id.isNotBlank()) sanitizeId(customer.id) else newDocId("cust")
        val docRef = userDoc(uid).collection("customers").document(docId)
        return executeWithTokenRetry(if (isEdit) OperationType.UPDATE else OperationType.CREATE, docRef.path) {
            val cleanName = customer.name.trim().take(120)
            require(cleanName.isNotEmpty()) { "اسم العميل مطلوب" }
            val pricing = if (customer.pricingType in AaishaConstants.PRICING_TYPES) customer.pricingType else "قطاعي"

            if (isEdit) {
                // Code is strictly locked after creation (cannot be modified or deleted)
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "phone" to customer.phone.trim().take(30),
                        "pricingType" to pricing,
                        "openingBalance" to max(0.0, customer.openingBalance),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingSnap = userDoc(uid).collection("customers").get().await()
                val existingCodes = existingSnap.documents.mapNotNull { it.getString("code") }
                val autoCode = com.example.data.model.AaishaCodeSequence.nextSequentialCode(existingCodes, 1001)
                docRef.set(
                    mapOf(
                        "code" to autoCode,
                        "name" to cleanName,
                        "phone" to customer.phone.trim().take(30),
                        "pricingType" to pricing,
                        "openingBalance" to max(0.0, customer.openingBalance),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun deleteCustomer(customerId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("customers").document(sanitizeId(customerId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            val custSnap = docRef.get().await()
            val custName = custSnap.getString("name").orEmpty().trim()
            val balance = custSnap.getDouble("openingBalance") ?: 0.0
            if (kotlin.math.abs(balance) > 0.001) {
                throw IllegalStateException("لا يمكن الحذف لارتباطه برصيد حسابي مفتوح")
            }
            if (custName.isNotEmpty() && custName != "عميل نقدي") {
                val salesSnap = userDoc(uid).collection("sales").get().await()
                val inSales = salesSnap.documents.any {
                    it.getString("customerName").orEmpty().equals(custName, ignoreCase = true)
                }
                val finSnap = userDoc(uid).collection("finance_entries").get().await()
                val inFin = finSnap.documents.any {
                    it.getString("partyName").orEmpty().equals(custName, ignoreCase = true)
                }
                val instSnap = userDoc(uid).collection("installments").get().await()
                val inInst = instSnap.documents.any {
                    it.getString("customerName").orEmpty().equals(custName, ignoreCase = true)
                }
                val retSnap = userDoc(uid).collection("returns").get().await()
                val inReturns = retSnap.documents.any {
                    it.getString("partyName").orEmpty().equals(custName, ignoreCase = true)
                }
                if (inSales || inFin || inInst || inReturns) {
                    throw IllegalStateException("لا يمكن الحذف لارتباطه بعمليات أو أرصدة حسابية مسجلة")
                }
            }
            docRef.delete().await()
        }
    }

    suspend fun recordCustomerPayment(
        customer: AaishaCustomer?,
        amount: Double,
        methodLabel: String,
        notes: String,
        vault: String = AaishaConstants.VAULT_CASH
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid/finance_entries"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            require(amount > 0.0) { "المبلغ المدفوع يجب أن يكون أكبر من صفر" }
            val partyName = (customer?.name ?: "عميل نقدي").take(120)
            val resolvedVault = when {
                vault in AaishaConstants.VAULT_TYPES -> vault
                methodLabel.contains("انستا") || methodLabel.contains("إنستا") -> AaishaConstants.VAULT_INSTAPAY
                else -> AaishaConstants.VAULT_CASH
            }
            val batch = db.batch()

            if (customer != null && customer.id.isNotBlank()) {
                val custRef = userDoc(uid).collection("customers").document(sanitizeId(customer.id))
                val updatedBalance = max(0.0, customer.openingBalance - amount)
                batch.update(
                    custRef,
                    mapOf(
                        "openingBalance" to updatedBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val finRef = userDoc(uid).collection("finance_entries").document(newDocId("pay"))
            batch.set(
                finRef,
                mapOf(
                    "kind" to "income",
                    "title" to "سداد عميل ($methodLabel) - $partyName".take(160),
                    "amount" to amount,
                    "partyName" to partyName,
                    "notes" to notes.trim().take(500),
                    "vault" to resolvedVault,
                    "entryDateMillis" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }
    }

    // ------------------------------------------------------------------------
    // Suppliers
    // ------------------------------------------------------------------------

    suspend fun saveSupplier(supplier: AaishaSupplier, isEdit: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docId = if (isEdit && supplier.id.isNotBlank()) sanitizeId(supplier.id) else newDocId("sup")
        val docRef = userDoc(uid).collection("suppliers").document(docId)
        return executeWithTokenRetry(if (isEdit) OperationType.UPDATE else OperationType.CREATE, docRef.path) {
            require(supplier.name.trim().isNotEmpty()) { "اسم المورد مطلوب" }

            if (isEdit) {
                // Code is strictly locked after creation (cannot be modified or deleted)
                docRef.update(supplier.toUpdateMap()).await()
            } else {
                val existingSnap = userDoc(uid).collection("suppliers").get().await()
                val existingCodes = existingSnap.documents.mapNotNull { it.getString("code") }
                val autoCode = com.example.data.model.AaishaCodeSequence.nextSequentialCode(existingCodes, 1001)
                docRef.set(supplier.toCreateMap(assignedCode = autoCode)).await()
            }
        }
    }

    suspend fun deleteSupplier(supplierId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("suppliers").document(sanitizeId(supplierId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            val supSnap = docRef.get().await()
            val supName = supSnap.getString("name").orEmpty().trim()
            val balance = supSnap.getDouble("balance") ?: 0.0
            if (kotlin.math.abs(balance) > 0.001) {
                throw IllegalStateException("لا يمكن الحذف لارتباطه برصيد حسابي مفتوح")
            }
            if (supName.isNotEmpty()) {
                val prodSnap = userDoc(uid).collection("products").get().await()
                val inProd = prodSnap.documents.any {
                    it.getString("supplierId") == supplierId ||
                        it.getString("supplierName").orEmpty().equals(supName, ignoreCase = true)
                }
                val finSnap = userDoc(uid).collection("finance_entries").get().await()
                val inFin = finSnap.documents.any {
                    it.getString("partyName").orEmpty().equals(supName, ignoreCase = true)
                }
                val retSnap = userDoc(uid).collection("returns").get().await()
                val inReturns = retSnap.documents.any {
                    it.getString("partyName").orEmpty().equals(supName, ignoreCase = true)
                }
                if (inProd || inFin || inReturns) {
                    throw IllegalStateException("لا يمكن الحذف لارتباطه بعمليات أو أرصدة حسابية مسجلة")
                }
            }
            docRef.delete().await()
        }
    }

    // ------------------------------------------------------------------------
    // Finance Entries
    // ------------------------------------------------------------------------

    suspend fun addFinanceEntry(
        kind: String,
        title: String,
        amount: Double,
        partyName: String,
        notes: String,
        vault: String = AaishaConstants.VAULT_MAIN_AUTO
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("finance_entries").document(newDocId("fin"))
        return executeWithTokenRetry(OperationType.CREATE, docRef.path) {
            require(kind in AaishaConstants.FINANCE_KINDS) { "نوع الحركة غير صحيح" }
            require(title.trim().isNotEmpty()) { "عنوان الحركة مطلوب" }
            require(amount >= 0.0) { "المبلغ غير صحيح" }
            val validVault = if (vault in AaishaConstants.VAULT_TYPES) vault else AaishaConstants.VAULT_MAIN_AUTO

            docRef.set(
                mapOf(
                    "kind" to kind,
                    "title" to title.trim().take(160),
                    "amount" to amount,
                    "partyName" to partyName.trim().take(120),
                    "notes" to notes.trim().take(500),
                    "vault" to validVault,
                    "entryDateMillis" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun transferBetweenVaults(
        fromVault: String,
        toVault: String,
        amount: Double,
        notes: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid/finance_entries"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            require(fromVault in AaishaConstants.VAULT_TYPES && toVault in AaishaConstants.VAULT_TYPES) {
                "اختر خزنة صحيحة"
            }
            require(fromVault != toVault) { "يجب اختيار خزنتين مختلفتين للتحويل" }
            require(amount > 0.0) { "مبلغ التحويل يجب أن يكون أكبر من صفر" }
            val nowMillis = System.currentTimeMillis()
            val batch = db.batch()
            val outRef = userDoc(uid).collection("finance_entries").document(newDocId("trfout"))
            batch.set(
                outRef,
                mapOf(
                    "kind" to "expense",
                    "title" to "تحويل صادر إلى $toVault".take(160),
                    "amount" to amount,
                    "partyName" to toVault,
                    "notes" to notes.trim().ifBlank { "تحويل بين الخزن" }.take(500),
                    "vault" to fromVault,
                    "entryDateMillis" to nowMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val inRef = userDoc(uid).collection("finance_entries").document(newDocId("trfin"))
            batch.set(
                inRef,
                mapOf(
                    "kind" to "income",
                    "title" to "تحويل وارد من $fromVault".take(160),
                    "amount" to amount,
                    "partyName" to fromVault,
                    "notes" to notes.trim().ifBlank { "تحويل بين الخزن" }.take(500),
                    "vault" to toVault,
                    "entryDateMillis" to nowMillis + 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }
    }

    suspend fun deleteFinanceEntry(entryId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("finance_entries").document(sanitizeId(entryId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            docRef.delete().await()
        }
    }

    // ------------------------------------------------------------------------
    // POS Sales
    // ------------------------------------------------------------------------

    suspend fun completePosSale(
        customerName: String,
        paymentType: String,
        cartItems: List<PosCartItem>,
        discount: Double,
        vault: String = AaishaConstants.VAULT_CASH,
        deliveryPhone: String = "",
        deliveryAddress: String = "",
        deliveryFee: Double = 0.0,
        customers: List<AaishaCustomer> = emptyList(),
        saleDateMillis: Long = System.currentTimeMillis(),
        paidAmount: Double = -1.0,
        invoiceType: String = AaishaConstants.INVOICE_TYPES.first()
    ): Result<AaishaSaleTransaction> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام عملية البيع."))
        val path = "users/$uid/sales"
        return executeWithTokenRetry(
            operationType = OperationType.WRITE,
            path = path,
            permissionDeniedMessage = "تعذر حفظ البيع بسبب نقص الصلاحيات. تحقق من صلاحيات الحساب أو قواعد قاعدة البيانات."
        ) {
            require(cartItems.isNotEmpty()) { "السلة فارغة" }
            val validPayment = if (paymentType in AaishaConstants.SALE_PAYMENT_TYPES) paymentType else "كاش"
            val validInvoiceType = invoiceType.trim().take(40).ifBlank { AaishaConstants.INVOICE_TYPES.first() }
            val subtotal = cartItems.sumOf { it.lineNetTotal }
            val cleanDiscount = max(0.0, discount).coerceAtMost(subtotal)
            val cleanDeliveryFee = if (validPayment == "دليفري") max(0.0, deliveryFee) else 0.0
            val total = max(0.0, subtotal - cleanDiscount + cleanDeliveryFee)
            val cleanPaid = when {
                paidAmount >= 0.0 -> paidAmount.coerceIn(0.0, total)
                validPayment == "آجل" -> 0.0
                else -> total
            }
            val remaining = max(0.0, total - cleanPaid)
            val summary = cartItems.joinToString(" | ") { item ->
                val qtyStr = if (kotlin.math.abs(item.quantity - kotlin.math.round(item.quantity)) < 0.001) {
                    item.quantity.toInt().toString()
                } else {
                    String.format(java.util.Locale.US, "%.1f", item.quantity)
                }
                if (item.discountAmount > 0.001) {
                    "${item.product.name} × $qtyStr (خصم ${String.format(java.util.Locale.US, "%.1f", item.discountAmount)})"
                } else {
                    "${item.product.name} × $qtyStr"
                }
            }.take(500)
            val cleanCustomer = customerName.trim().ifBlank { "عميل نقدي" }.take(120)
            val effectiveDateMillis = if (saleDateMillis > 0L) saleDateMillis else System.currentTimeMillis()

            val matchedCustomer = customers.firstOrNull {
                it.name.equals(cleanCustomer, ignoreCase = true)
            }
            if (remaining > 0.001 && matchedCustomer == null) {
                throw IllegalArgumentException("يرجى اختيار عميل مسجل عند وجود مبلغ متبقي على الفاتورة")
            }

            val existingSalesSnap = userDoc(uid).collection("sales").get().await()
            val existingInvNumbers = existingSalesSnap.documents.mapNotNull { it.getString("invoiceNumber") }
            val invoiceNumber = com.example.data.model.AaishaCodeSequence.nextNumericInvoiceCode(
                existingCodes = existingInvNumbers,
                startFrom = 1001
            )

            val resolvedVault = when (validPayment) {
                "كاش" -> AaishaConstants.VAULT_CASH
                "انستا باي" -> AaishaConstants.VAULT_INSTAPAY
                "دليفري" -> if (vault in AaishaConstants.VAULT_TYPES) vault else AaishaConstants.VAULT_CASH
                else -> AaishaConstants.VAULT_CASH
            }

            if (validPayment == "دليفري") {
                require(deliveryAddress.trim().isNotEmpty() || deliveryPhone.trim().isNotEmpty()) {
                    "أدخل عنوان أو هاتف التوصيل لإتمام فاتورة الدليفري"
                }
            }

            val batch = db.batch()
            val saleId = newDocId("sale")
            val saleRef = userDoc(uid).collection("sales").document(saleId)
            batch.set(
                saleRef,
                mapOf(
                    "invoiceNumber" to invoiceNumber,
                    "invoiceType" to validInvoiceType,
                    "customerName" to cleanCustomer,
                    "paymentType" to validPayment,
                    "vault" to resolvedVault,
                    "subtotal" to subtotal,
                    "discount" to cleanDiscount,
                    "deliveryFee" to cleanDeliveryFee,
                    "total" to total,
                    "paidAmount" to cleanPaid,
                    "remainingAmount" to remaining,
                    "deliveryPhone" to deliveryPhone.trim().take(30),
                    "deliveryAddress" to deliveryAddress.trim().take(200),
                    "itemsSummary" to summary,
                    "saleDateMillis" to effectiveDateMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (remaining > 0.001 && matchedCustomer != null && matchedCustomer.id.isNotBlank()) {
                val custRef = userDoc(uid).collection("customers").document(sanitizeId(matchedCustomer.id))
                batch.update(
                    custRef,
                    mapOf(
                        "openingBalance" to (matchedCustomer.openingBalance + remaining),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (cleanPaid > 0.001) {
                val finRef = userDoc(uid).collection("finance_entries").document(newDocId("sin"))
                batch.set(
                    finRef,
                    mapOf(
                        "kind" to "income",
                        "invoiceNumber" to invoiceNumber,
                        "title" to "فاتورة $invoiceNumber ($validPayment) - $cleanCustomer".take(160),
                        "amount" to cleanPaid,
                        "paidAmount" to cleanPaid,
                        "remainingAmount" to remaining,
                        "partyName" to cleanCustomer,
                        "notes" to summary,
                        "vault" to resolvedVault,
                        "entryDateMillis" to effectiveDateMillis,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            for (item in cartItems) {
                val pRef = userDoc(uid).collection("products").document(sanitizeId(item.product.id))
                val newQty = max(0.0, item.product.quantity - item.quantity)
                batch.update(
                    pRef,
                    mapOf(
                        "quantity" to newQty,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            AaishaSaleTransaction(
                id = saleId,
                invoiceNumber = invoiceNumber,
                invoiceType = validInvoiceType,
                customerName = cleanCustomer,
                paymentType = validPayment,
                vault = resolvedVault,
                subtotal = subtotal,
                discount = cleanDiscount,
                deliveryFee = cleanDeliveryFee,
                total = total,
                paidAmount = cleanPaid,
                remainingAmount = remaining,
                deliveryPhone = deliveryPhone.trim().take(30),
                deliveryAddress = deliveryAddress.trim().take(200),
                itemsSummary = summary,
                saleDateMillis = effectiveDateMillis
            )
        }
    }

    suspend fun updateSaleInvoiceDate(saleId: String, newDateMillis: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        if (saleId.isBlank()) return Result.failure(IllegalArgumentException("معرف الفاتورة مطلوب"))
        val docRef = userDoc(uid).collection("sales").document(sanitizeId(saleId))
        return executeWithTokenRetry(OperationType.UPDATE, docRef.path) {
            require(newDateMillis > 0L) { "تاريخ غير صالح" }
            docRef.update(
                mapOf(
                    "saleDateMillis" to newDateMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateSaleInvoice(
        sale: AaishaSaleTransaction,
        newCustomerName: String,
        newPaymentType: String,
        newDiscount: Double,
        newPaidAmount: Double,
        newDateMillis: Long,
        customers: List<AaishaCustomer> = emptyList(),
        newInvoiceType: String = sale.invoiceType
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        if (sale.id.isBlank()) return Result.failure(IllegalArgumentException("معرف الفاتورة مطلوب"))
        val docRef = userDoc(uid).collection("sales").document(sanitizeId(sale.id))
        return executeWithTokenRetry(OperationType.UPDATE, docRef.path) {
            val cleanCustomer = newCustomerName.trim().ifBlank { "عميل نقدي" }.take(120)
            val validPayment = if (newPaymentType in AaishaConstants.SALE_PAYMENT_TYPES) newPaymentType else sale.paymentType
            val validInvoiceType = newInvoiceType.trim().take(40).ifBlank { sale.invoiceType.ifBlank { AaishaConstants.INVOICE_TYPES.first() } }
            val cleanDiscount = max(0.0, newDiscount).coerceAtMost(sale.subtotal)
            val newTotal = max(0.0, sale.subtotal - cleanDiscount + sale.deliveryFee)
            val cleanPaid = newPaidAmount.coerceIn(0.0, newTotal)
            val newRemaining = max(0.0, newTotal - cleanPaid)
            val effectiveDate = if (newDateMillis > 0L) newDateMillis else sale.saleDateMillis

            val batch = db.batch()
            batch.update(
                docRef,
                mapOf(
                    "invoiceType" to validInvoiceType,
                    "customerName" to cleanCustomer,
                    "paymentType" to validPayment,
                    "discount" to cleanDiscount,
                    "total" to newTotal,
                    "paidAmount" to cleanPaid,
                    "remainingAmount" to newRemaining,
                    "saleDateMillis" to effectiveDate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Adjust customer balance delta if customer matches and same customer
            val prevRemaining = sale.remainingAmount
            val deltaRemaining = newRemaining - prevRemaining
            if (kotlin.math.abs(deltaRemaining) > 0.001) {
                val matchedCustomer = customers.firstOrNull { it.name.equals(cleanCustomer, ignoreCase = true) }
                if (matchedCustomer != null && matchedCustomer.id.isNotBlank()) {
                    val custRef = userDoc(uid).collection("customers").document(sanitizeId(matchedCustomer.id))
                    batch.update(
                        custRef,
                        mapOf(
                            "openingBalance" to max(0.0, matchedCustomer.openingBalance + deltaRemaining),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
        }
    }

    suspend fun deleteSaleInvoice(
        sale: AaishaSaleTransaction,
        customers: List<AaishaCustomer> = emptyList()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        if (sale.id.isBlank()) return Result.failure(IllegalArgumentException("معرف الفاتورة مطلوب"))
        val docRef = userDoc(uid).collection("sales").document(sanitizeId(sale.id))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            val batch = db.batch()
            batch.delete(docRef)
            if (sale.invoiceNumber.isNotBlank()) {
                val finSnap = userDoc(uid).collection("finance_entries")
                    .whereEqualTo("invoiceNumber", sale.invoiceNumber)
                    .get()
                    .await()
                finSnap.documents.forEach { batch.delete(it.reference) }
            }
            if (sale.remainingAmount > 0.001) {
                val matchedCustomer = customers.firstOrNull { it.name.equals(sale.customerName, ignoreCase = true) }
                if (matchedCustomer != null && matchedCustomer.id.isNotBlank()) {
                    val custRef = userDoc(uid).collection("customers").document(sanitizeId(matchedCustomer.id))
                    batch.update(
                        custRef,
                        mapOf(
                            "openingBalance" to max(0.0, matchedCustomer.openingBalance - sale.remainingAmount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
        }
    }

    // ------------------------------------------------------------------------
    // Purchases & Customer Returns
    // ------------------------------------------------------------------------

    suspend fun recordPurchaseOrReturn(
        isReturn: Boolean,
        partyName: String,
        items: List<PurchaseLineItem>,
        notes: String,
        existingProducts: List<AaishaProduct>,
        invoiceDateMillis: Long = System.currentTimeMillis(),
        paidAmount: Double = -1.0,
        suppliers: List<AaishaSupplier> = emptyList()
    ): Result<AaishaFinanceEntry> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid/finance_entries"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            require(items.isNotEmpty()) { "أضف صنفاً واحداً على الأقل" }
            val netTotal = items.sumOf { max(0.0, it.unitPrice) * max(0.0, it.quantity) }
            val cleanPaid = if (paidAmount >= 0.0) paidAmount.coerceIn(0.0, netTotal) else netTotal
            val remaining = max(0.0, netTotal - cleanPaid)
            val cleanParty = partyName.trim().ifBlank { if (isReturn) "عميل نقدي" else "مورد عام" }.take(120)
            val summary = items.joinToString(" | ") { "${it.name} × ${it.quantity.toInt()}" }
                .let { if (notes.isNotBlank()) "$it — $notes" else it }
                .take(500)
            val effectiveDateMillis = if (invoiceDateMillis > 0L) invoiceDateMillis else System.currentTimeMillis()
            val targetKind = if (isReturn) "return" else "purchase"

            val existingFinSnap = userDoc(uid).collection("finance_entries").get().await()
            val existingInvoiceCodes = existingFinSnap.documents
                .filter { it.getString("kind") == targetKind }
                .mapNotNull { doc ->
                    val stored = doc.getString("invoiceNumber")?.trim().orEmpty()
                    if (stored.isNotEmpty()) stored
                    else {
                        val t = doc.getString("title").orEmpty()
                        Regex("(\\d+)").findAll(t).lastOrNull()?.value
                    }
                }
            val autoInvoiceNumber = com.example.data.model.AaishaCodeSequence.nextNumericInvoiceCode(
                existingCodes = existingInvoiceCodes,
                startFrom = 1001
            )

            val batch = db.batch()
            val prefix = if (isReturn) "ret" else "pur"
            val entryId = newDocId(prefix)
            val finRef = userDoc(uid).collection("finance_entries").document(entryId)
            val titleText = "${if (isReturn) "مرتجع عميل" else "فاتورة مشتريات"} $autoInvoiceNumber - $cleanParty".take(160)
            batch.set(
                finRef,
                mapOf(
                    "kind" to targetKind,
                    "invoiceNumber" to autoInvoiceNumber,
                    "title" to titleText,
                    "amount" to netTotal,
                    "paidAmount" to cleanPaid,
                    "remainingAmount" to remaining,
                    "partyName" to cleanParty,
                    "notes" to summary,
                    "vault" to AaishaConstants.VAULT_MAIN_AUTO,
                    "entryDateMillis" to effectiveDateMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (!isReturn && remaining > 0.001) {
                val matchedSupplier = suppliers.firstOrNull { it.name.equals(cleanParty, ignoreCase = true) }
                if (matchedSupplier != null && matchedSupplier.id.isNotBlank()) {
                    val supRef = userDoc(uid).collection("suppliers").document(sanitizeId(matchedSupplier.id))
                    batch.update(
                        supRef,
                        mapOf(
                            "balance" to (matchedSupplier.balance + remaining),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            // Match AaishaStoreController: purchases add/update stock in مخزن فرعي المحل
            if (!isReturn) {
                val trackedSkus = existingProducts.map { it.sku }.toMutableList()
                for (row in items) {
                    val cleanName = row.name.trim().take(120)
                    if (cleanName.isEmpty() || row.quantity <= 0.0) continue
                    val match = existingProducts.firstOrNull {
                        it.name == cleanName && it.warehouse == AaishaConstants.SHOP_WAREHOUSE
                    }
                    if (match != null) {
                        val pRef = userDoc(uid).collection("products").document(sanitizeId(match.id))
                        batch.update(
                            pRef,
                            mapOf(
                                "quantity" to (match.quantity + row.quantity),
                                "costPrice" to if (row.unitPrice > 0.0) row.unitPrice else match.costPrice,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val pRef = userDoc(uid).collection("products").document(newDocId("p"))
                        val genSku = com.example.data.model.AaishaCodeSequence.nextSequentialCode(trackedSkus, 1001)
                        trackedSkus.add(genSku)
                        val sellP = max(0.0, row.unitPrice * 1.25)
                        batch.set(
                            pRef,
                            mapOf(
                                "sku" to genSku,
                                "barcodes" to listOf(genSku),
                                "name" to cleanName,
                                "category" to AaishaConstants.DEFAULT_GROUP_NAME,
                                "mainGroup" to AaishaConstants.DEFAULT_GROUP_NAME,
                                "subGroup" to AaishaConstants.DEFAULT_GROUP_NAME,
                                "costPrice" to max(0.0, row.unitPrice),
                                "sellPrice" to sellP,
                                "wholesalePrice" to max(0.0, row.unitPrice * 1.15),
                                "superWholesalePrice" to max(0.0, row.unitPrice * 1.10),
                                "minSellPrice" to max(0.0, row.unitPrice),
                                "warehouse" to AaishaConstants.SHOP_WAREHOUSE,
                                "quantity" to row.quantity,
                                "minQuantity" to 2.0,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            batch.commit().await()
            AaishaFinanceEntry(
                id = entryId,
                kind = targetKind,
                invoiceNumber = autoInvoiceNumber,
                title = titleText,
                amount = netTotal,
                paidAmount = cleanPaid,
                remainingAmount = remaining,
                partyName = cleanParty,
                notes = summary,
                vault = AaishaConstants.VAULT_MAIN_AUTO,
                entryDateMillis = effectiveDateMillis
            )
        }
    }

    suspend fun updateFinanceEntryDate(entryId: String, newDateMillis: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        if (entryId.isBlank()) return Result.failure(IllegalArgumentException("معرف الفاتورة مطلوب"))
        val docRef = userDoc(uid).collection("finance_entries").document(sanitizeId(entryId))
        return executeWithTokenRetry(OperationType.UPDATE, docRef.path) {
            require(newDateMillis > 0L) { "تاريخ غير صالح" }
            docRef.update(
                mapOf(
                    "entryDateMillis" to newDateMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // ------------------------------------------------------------------------
    // Cloud Backups, Retention Plan & Local JSON Serialization
    // ------------------------------------------------------------------------

    fun buildBackupJson(
        products: List<AaishaProduct>,
        customers: List<AaishaCustomer>,
        suppliers: List<AaishaSupplier>,
        financeEntries: List<AaishaFinanceEntry>,
        sales: List<AaishaSaleTransaction>
    ): String = buildSelectiveBackupJson(
        products = products,
        customers = customers,
        suppliers = suppliers,
        financeEntries = financeEntries,
        sales = sales,
        incProducts = true,
        incCustomers = true,
        incSuppliers = true,
        incSales = true,
        incFinance = true
    )

    fun buildSelectiveBackupJson(
        products: List<AaishaProduct>,
        customers: List<AaishaCustomer>,
        suppliers: List<AaishaSupplier>,
        financeEntries: List<AaishaFinanceEntry>,
        sales: List<AaishaSaleTransaction>,
        incProducts: Boolean,
        incCustomers: Boolean,
        incSuppliers: Boolean,
        incSales: Boolean,
        incFinance: Boolean
    ): String {
        val root = JSONObject()
        root.put("app", "aaisha-soft")
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))

        val data = JSONObject()
        if (incProducts) {
            data.put("products", JSONArray().apply {
                products.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("sku", p.sku)
                        put("barcodes", JSONArray(p.allCodes()))
                        put("name", p.name)
                        put("category", p.category)
                        put("categoryId", p.categoryId)
                        put("mainGroup", p.mainGroup)
                        put("subGroup", p.subGroup)
                        put("supplierId", p.supplierId)
                        put("supplierName", p.supplierName)
                        put("costPrice", p.costPrice)
                        put("sellPrice", p.sellPrice)
                        put("wholesalePrice", p.wholesalePrice)
                        put("superWholesalePrice", p.superWholesalePrice)
                        put("minSellPrice", p.minSellPrice)
                        put("taxRatePercent", p.taxRatePercent)
                        put("taxInclusive", p.taxInclusive)
                        put("warehouse", p.warehouse)
                        put("originCountry", p.originCountry)
                        put("shelfLocation", p.shelfLocation)
                        put("quantity", p.quantity)
                        put("minQuantity", p.minQuantity)
                    })
                }
            })
        }
        if (incCustomers) {
            data.put("customers", JSONArray().apply {
                customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("code", c.code)
                        put("name", c.name)
                        put("phone", c.phone)
                        put("pricingType", c.pricingType)
                        put("openingBalance", c.openingBalance)
                    })
                }
            })
        }
        if (incSuppliers) {
            data.put("suppliers", JSONArray().apply {
                suppliers.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("code", s.code)
                        put("name", s.name)
                        put("phone", s.phone)
                        put("address", s.address)
                        put("email", s.email)
                        put("taxNumber", s.taxNumber)
                        put("notes", s.notes)
                        put("balance", s.balance)
                        put("active", s.active)
                    })
                }
            })
        }
        if (incFinance) {
            data.put("finance", JSONArray().apply {
                financeEntries.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("kind", f.kind)
                        put("invoiceNumber", f.invoiceNumber)
                        put("title", f.title)
                        put("amount", f.amount)
                        put("paidAmount", f.paidAmount)
                        put("remainingAmount", f.remainingAmount)
                        put("partyName", f.partyName)
                        put("notes", f.notes)
                        put("entryDateMillis", f.entryDateMillis)
                    })
                }
            })
        }
        if (incSales) {
            data.put("sales", JSONArray().apply {
                sales.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("invoiceNumber", s.invoiceNumber)
                        put("customerName", s.customerName)
                        put("paymentType", s.paymentType)
                        put("subtotal", s.subtotal)
                        put("discount", s.discount)
                        put("total", s.total)
                        put("paidAmount", s.paidAmount)
                        put("remainingAmount", s.remainingAmount)
                        put("itemsSummary", s.itemsSummary)
                        put("saleDateMillis", s.saleDateMillis)
                    })
                }
            })
        }
        root.put("data", data)
        return root.toString(2)
    }

    suspend fun uploadCloudBackup(
        accountEmail: String,
        products: List<AaishaProduct>,
        customers: List<AaishaCustomer>,
        suppliers: List<AaishaSupplier>,
        financeEntries: List<AaishaFinanceEntry>,
        sales: List<AaishaSaleTransaction>,
        existingBackups: List<AaishaCloudBackup>,
        profile: UserProfile?
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("cloud_backups").document(newDocId("cld"))
        return executeWithTokenRetry(OperationType.CREATE, docRef.path) {
            val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
            val name = "aaisha_cloud_$stamp.json"
            val json = buildBackupJson(products, customers, suppliers, financeEntries, sales)
            require(json.length <= 900_000) { "حجم النسخة السحابية تجاوز الحد المسموح" }
            val count = (products.size + customers.size + suppliers.size + financeEntries.size + sales.size).toLong()

            docRef.set(
                mapOf(
                    "name" to name.take(120),
                    "accountEmail" to accountEmail.ifBlank { "google-account" }.take(150),
                    "itemCount" to count,
                    "payloadJson" to json,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            name
        }
    }

    suspend fun restoreFromBackupJson(jsonString: String): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            val root = JSONObject(jsonString)
            val data = root.optJSONObject("data")
                ?: throw IllegalArgumentException("صيغة ملف النسخة الاحتياطية غير صالحة")

            // Clear existing collections in chunks, then restore
            val collections = listOf("products", "customers", "suppliers", "finance_entries", "sales")
            val ops = mutableListOf<suspend (com.google.firebase.firestore.WriteBatch) -> Unit>()

            for (col in collections) {
                val existingSnap = userDoc(uid).collection(col).get().await()
                for (doc in existingSnap.documents) {
                    ops.add { b -> b.delete(doc.reference) }
                }
            }

            var restoredCount = 0

            data.optJSONArray("products")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id", newDocId("p")))
                    val ref = userDoc(uid).collection("products").document(id)
                    val wh = o.optString("warehouse", AaishaConstants.SHOP_WAREHOUSE)
                    val validWh = if (wh in AaishaConstants.WAREHOUSES) wh else AaishaConstants.SHOP_WAREHOUSE
                    val skuStr = o.optString("sku", "SKU-$i").ifBlank { "SKU-$i" }.take(64)
                    val barcodeList = mutableListOf<String>()
                    o.optJSONArray("barcodes")?.let { bArr ->
                        for (j in 0 until bArr.length()) {
                            val b = bArr.optString(j).trim().take(64)
                            if (b.isNotEmpty()) barcodeList.add(b)
                        }
                    }
                    val mergedBarcodes = (listOf(skuStr) + barcodeList).distinct().take(30)
                    val mainGrp = o.optString("mainGroup", o.optString("category", "عام")).ifBlank { "عام" }.take(60)
                    val subGrp = o.optString("subGroup", "عام").ifBlank { "عام" }.take(60)
                    val map = linkedMapOf<String, Any>(
                        "sku" to skuStr,
                        "barcodes" to mergedBarcodes,
                        "name" to o.optString("name", "صنف").ifBlank { "صنف" }.take(120),
                        "category" to o.optString("category", mainGrp).ifBlank { mainGrp }.take(60),
                        "categoryId" to o.optString("categoryId", "").take(128),
                        "mainGroup" to mainGrp,
                        "subGroup" to subGrp,
                        "supplierId" to o.optString("supplierId", "").take(128),
                        "supplierName" to o.optString("supplierName", "").take(120),
                        "costPrice" to max(0.0, o.optDouble("costPrice", 0.0)),
                        "sellPrice" to max(0.0, o.optDouble("sellPrice", 0.0)),
                        "wholesalePrice" to max(0.0, o.optDouble("wholesalePrice", 0.0)),
                        "superWholesalePrice" to max(0.0, o.optDouble("superWholesalePrice", 0.0)),
                        "minSellPrice" to max(0.0, o.optDouble("minSellPrice", 0.0)),
                        "taxRatePercent" to o.optDouble("taxRatePercent", 14.0).coerceIn(0.0, 100.0),
                        "taxInclusive" to o.optBoolean("taxInclusive", false),
                        "warehouse" to validWh,
                        "originCountry" to o.optString("originCountry", "").take(60),
                        "shelfLocation" to o.optString("shelfLocation", "").take(60),
                        "quantity" to max(0.0, o.optDouble("quantity", 0.0)),
                        "minQuantity" to max(0.0, o.optDouble("minQuantity", 2.0)),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    ops.add { b -> b.set(ref, map) }
                    restoredCount++
                }
            }

            data.optJSONArray("customers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id", newDocId("cust")))
                    val ref = userDoc(uid).collection("customers").document(id)
                    val pt = o.optString("pricingType", "قطاعي")
                    val validPt = if (pt in AaishaConstants.PRICING_TYPES) pt else "قطاعي"
                    val map = mapOf(
                        "code" to o.optString("code", "C-$i").ifBlank { "C-$i" }.take(40),
                        "name" to o.optString("name", "عميل").ifBlank { "عميل" }.take(120),
                        "phone" to o.optString("phone", "").take(30),
                        "pricingType" to validPt,
                        "openingBalance" to max(0.0, o.optDouble("openingBalance", 0.0)),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    ops.add { b -> b.set(ref, map) }
                    restoredCount++
                }
            }

            data.optJSONArray("suppliers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id", newDocId("sup")))
                    val ref = userDoc(uid).collection("suppliers").document(id)
                    val map = mapOf(
                        "code" to o.optString("code", "S-$i").ifBlank { "S-$i" }.take(40),
                        "name" to o.optString("name", "مورد").ifBlank { "مورد" }.take(120),
                        "phone" to o.optString("phone", "").take(30),
                        "address" to o.optString("address", "").take(200),
                        "email" to o.optString("email", "").take(150),
                        "taxNumber" to o.optString("taxNumber", "").take(40),
                        "notes" to o.optString("notes", "").take(500),
                        "balance" to o.optDouble("balance", 0.0),
                        "active" to o.optBoolean("active", true),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    ops.add { b -> b.set(ref, map) }
                    restoredCount++
                }
            }

            data.optJSONArray("finance")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id", newDocId("fin")))
                    val ref = userDoc(uid).collection("finance_entries").document(id)
                    val kind = o.optString("kind", "expense")
                    val validKind = if (kind in AaishaConstants.FINANCE_KINDS) kind else "expense"
                    val finAmount = max(0.0, o.optDouble("amount", 0.0))
                    val finPaid = if (o.has("paidAmount")) max(0.0, o.optDouble("paidAmount", finAmount)) else finAmount
                    val finRem = if (o.has("remainingAmount")) max(0.0, o.optDouble("remainingAmount", 0.0)) else max(0.0, finAmount - finPaid)
                    val map = mapOf(
                        "kind" to validKind,
                        "invoiceNumber" to o.optString("invoiceNumber", "").take(40),
                        "title" to o.optString("title", "حركة مالية").ifBlank { "حركة مالية" }.take(160),
                        "amount" to finAmount,
                        "paidAmount" to finPaid,
                        "remainingAmount" to finRem,
                        "partyName" to o.optString("partyName", "").take(120),
                        "notes" to o.optString("notes", "").take(500),
                        "entryDateMillis" to max(0L, o.optLong("entryDateMillis", System.currentTimeMillis())),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    ops.add { b -> b.set(ref, map) }
                    restoredCount++
                }
            }

            data.optJSONArray("sales")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = sanitizeId(o.optString("id", newDocId("sale")))
                    val ref = userDoc(uid).collection("sales").document(id)
                    val pt = o.optString("paymentType", "نقدي")
                    val validPt = if (pt in AaishaConstants.SALE_PAYMENT_TYPES) pt else "نقدي"
                    val sTotal = max(0.0, o.optDouble("total", 0.0))
                    val sPaid = if (o.has("paidAmount")) max(0.0, o.optDouble("paidAmount", sTotal)) else sTotal
                    val sRem = if (o.has("remainingAmount")) max(0.0, o.optDouble("remainingAmount", 0.0)) else max(0.0, sTotal - sPaid)
                    val map = mapOf(
                        "invoiceNumber" to o.optString("invoiceNumber", "").take(40),
                        "customerName" to o.optString("customerName", "نقدي").ifBlank { "نقدي" }.take(120),
                        "paymentType" to validPt,
                        "subtotal" to max(0.0, o.optDouble("subtotal", 0.0)),
                        "discount" to max(0.0, o.optDouble("discount", 0.0)),
                        "total" to sTotal,
                        "paidAmount" to sPaid,
                        "remainingAmount" to sRem,
                        "itemsSummary" to o.optString("itemsSummary", "").take(500),
                        "saleDateMillis" to max(0L, o.optLong("saleDateMillis", System.currentTimeMillis())),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    ops.add { b -> b.set(ref, map) }
                    restoredCount++
                }
            }

            // Commit in chunks of 400 to stay well under Firestore 500-write batch limit
            for (chunk in ops.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { applyOp -> applyOp(batch) }
                batch.commit().await()
            }

            restoredCount
        }
    }

    suspend fun deleteCloudBackup(backupId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("cloud_backups").document(sanitizeId(backupId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            docRef.delete().await()
        }
    }

    suspend fun updateBackupSettings(
        autoUpload: Boolean,
        autoDownload: Boolean,
        retentionMode: String,
        retentionDays: Int,
        retentionKeepLast: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid)
        return executeWithTokenRetry(OperationType.UPDATE, docRef.path) {
            val cleanMode = if (retentionMode == "keep_last_n") "keep_last_n" else "older_than_days"
            docRef.update(
                mapOf(
                    "autoUpload" to autoUpload,
                    "autoDownload" to autoDownload,
                    "retentionMode" to cleanMode,
                    "retentionDays" to retentionDays.coerceIn(1, 3650).toLong(),
                    "retentionKeepLast" to retentionKeepLast.coerceIn(1, 500).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun runRetentionPlan(
        backups: List<AaishaCloudBackup>,
        mode: String,
        days: Int,
        keepLast: Int,
        dryRun: Boolean
    ): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid/cloud_backups"
        return executeWithTokenRetry(OperationType.DELETE, path) {
            val sorted = backups.sortedByDescending { it.createdAt?.seconds ?: 0L }
            val cutoffMillis = System.currentTimeMillis() - (days.coerceAtLeast(1) * 86_400_000L)
            val toDelete = if (mode == "keep_last_n") {
                if (sorted.size > keepLast) sorted.drop(keepLast) else emptyList()
            } else {
                sorted.filter { b ->
                    val ms = b.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    ms < cutoffMillis
                }
            }

            if (!dryRun && toDelete.isNotEmpty()) {
                for (chunk in toDelete.chunked(400)) {
                    val batch = db.batch()
                    for (item in chunk) {
                        batch.delete(userDoc(uid).collection("cloud_backups").document(sanitizeId(item.id)))
                    }
                    batch.commit().await()
                }
            }
            toDelete.size
        }
    }

    suspend fun deleteSelectedDataSections(
        delProducts: Boolean,
        delCustomers: Boolean,
        delSuppliers: Boolean,
        delSales: Boolean,
        delFinance: Boolean
    ): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid"
        return executeWithTokenRetry(OperationType.DELETE, path) {
            val targetCols = buildList {
                if (delProducts) add("products")
                if (delCustomers) add("customers")
                if (delSuppliers) add("suppliers")
                if (delSales) add("sales")
                if (delFinance) add("finance_entries")
            }
            if (targetCols.isEmpty()) return@executeWithTokenRetry 0

            val refs = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            for (col in targetCols) {
                val snap = userDoc(uid).collection(col).get().await()
                snap.documents.forEach { refs.add(it.reference) }
            }
            for (chunk in refs.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            refs.size
        }
    }

    suspend fun formatAndRestructureDatabase(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            val cols = listOf(
                "products", "categories", "customers", "suppliers", "finance_entries", "sales",
                "cloud_backups", "expenses", "returns", "installments", "employees"
            )
            val refs = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            for (col in cols) {
                val snap = userDoc(uid).collection(col).get().await()
                snap.documents.forEach { refs.add(it.reference) }
            }
            for (chunk in refs.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            // Re-initialize clean restructured baseline defaults
            val initBatch = db.batch()
            val defaultCat = userDoc(uid).collection("categories").document("cat-general")
            initBatch.set(
                defaultCat,
                AaishaCategory(
                    name = AaishaConstants.DEFAULT_GROUP_NAME,
                    parentGroupName = AaishaConstants.DEFAULT_GROUP_NAME,
                    description = "الفئة الافتراضية العامة للأصناف",
                    defaultTaxRatePercent = 14.0,
                    sortOrder = 0,
                    active = true
                ).toCreateMap()
            )
            val defaultCust = userDoc(uid).collection("customers").document("c-default-cash")
            initBatch.set(
                defaultCust,
                mapOf(
                    "code" to "1001",
                    "name" to "عميل نقدي",
                    "phone" to "",
                    "pricingType" to "قطاعي",
                    "openingBalance" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val defaultSup = userDoc(uid).collection("suppliers").document("sup-default-internal")
            initBatch.set(
                defaultSup,
                AaishaSupplier(
                    code = "1001",
                    name = "مورد داخلي",
                    phone = "0",
                    address = "",
                    balance = 0.0,
                    active = true
                ).toCreateMap("1001")
            )
            initBatch.commit().await()
        }
    }

    // ------------------------------------------------------------------------
    // Employees & Hiring Documents
    // ------------------------------------------------------------------------

    suspend fun saveEmployee(employee: AaishaEmployee, isEdit: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docId = if (isEdit && employee.id.isNotBlank()) sanitizeId(employee.id) else newDocId("emp")
        val docRef = userDoc(uid).collection("employees").document(docId)
        return executeWithTokenRetry(if (isEdit) OperationType.UPDATE else OperationType.CREATE, docRef.path) {
            val cleanName = employee.name.trim().take(120)
            require(cleanName.isNotEmpty()) { "اسم الموظف مطلوب" }
            val cleanStatus = if (employee.status in AaishaConstants.EMPLOYEE_STATUSES) employee.status else "نشط"
            val cleanRoleType = if (employee.roleType in AaishaConstants.EMPLOYEE_ROLE_TYPES) employee.roleType else "موظف"
            val cleanLeaveUnit = if (employee.leaveUnit in AaishaConstants.LEAVE_UNITS) employee.leaveUnit else "أيام"
            val cleanPayoutStatus = if (employee.payoutStatus in AaishaConstants.PAYOUT_STATUSES) employee.payoutStatus else "معلق"
            val fields = mutableMapOf<String, Any>(
                "name" to cleanName,
                "jobTitle" to employee.jobTitle.trim().take(80),
                "department" to employee.department.trim().take(80),
                "roleType" to cleanRoleType,
                "phone" to employee.phone.trim().take(30),
                "nationalId" to employee.nationalId.trim().take(30),
                "baseSalary" to max(0.0, employee.baseSalary),
                "bonus" to max(0.0, employee.bonus),
                "deductions" to max(0.0, employee.deductions),
                "penalties" to max(0.0, employee.penalties),
                "advances" to max(0.0, employee.advances),
                "profitSharePercent" to employee.profitSharePercent.coerceIn(0.0, 100.0),
                "profitShareAmount" to max(0.0, employee.profitShareAmount),
                "employeeExpense" to max(0.0, employee.employeeExpense),
                "workingDays" to employee.workingDays.coerceIn(0, 31),
                "monthDays" to employee.monthDays.coerceIn(1, 31),
                "leaveUnit" to cleanLeaveUnit,
                "leaveDuration" to employee.leaveDuration.coerceIn(0, 365),
                "leaveNotes" to employee.leaveNotes.trim().take(300),
                "leaveRequestDocPath" to employee.leaveRequestDocPath.trim().take(400),
                "payoutStatus" to cleanPayoutStatus,
                "hireDate" to employee.hireDate.trim().take(40),
                "attendanceScore" to employee.attendanceScore.coerceIn(0, 100),
                "performanceRating" to employee.performanceRating.coerceIn(1, 5),
                "status" to cleanStatus,
                "notes" to employee.notes.trim().take(500),
                "docIdFrontPath" to employee.docIdFrontPath.trim().take(400),
                "docIdBackPath" to employee.docIdBackPath.trim().take(400),
                "docCriminalPath" to employee.docCriminalPath.trim().take(400),
                "docBirthPath" to employee.docBirthPath.trim().take(400),
                "docEducationPath" to employee.docEducationPath.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isEdit) {
                // Code stays strictly locked after creation (cannot be modified)
                docRef.update(fields).await()
            } else {
                val existingSnap = userDoc(uid).collection("employees").get().await()
                val existingCodes = existingSnap.documents.mapNotNull { it.getString("code") }
                val autoCode = com.example.data.model.AaishaCodeSequence.nextSequentialCode(existingCodes, 1001)
                fields["code"] = autoCode
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            }
        }
    }

    suspend fun deleteEmployee(employeeId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("employees").document(sanitizeId(employeeId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            docRef.delete().await()
        }
    }

    // ------------------------------------------------------------------------
    // Protected Installment Sales & Guarantors
    // ------------------------------------------------------------------------

    suspend fun createInstallmentContract(contract: AaishaInstallmentContract): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("installments").document(newDocId("inst"))
        return executeWithTokenRetry(OperationType.CREATE, docRef.path) {
            val cleanCustomer = contract.customerName.trim().take(120)
            val cleanProduct = contract.productName.trim().take(160)
            val cleanGuarantor = contract.guarantorName.trim().take(120)
            require(cleanCustomer.isNotEmpty()) { "اسم العميل مطلوب" }
            require(cleanProduct.isNotEmpty()) { "اسم الصنف أو البيان مطلوب" }
            require(cleanGuarantor.isNotEmpty()) { "اسم الضامن مطلوب لحماية العقد" }
            require(contract.clausesAccepted) { "يجب الموافقة على بنود الحماية والضمانات" }
            val guaranteeType = if (contract.guaranteeType in AaishaConstants.GUARANTEE_TYPES) contract.guaranteeType else AaishaConstants.GUARANTEE_TYPES.first()
            val status = if (contract.remainingAmount <= 0.0) "مكتمل" else "نشط"
            val nowMillis = System.currentTimeMillis()
            val cleanContractNum = contract.contractNumber.trim().take(40).ifBlank { "INS-${nowMillis.toString().takeLast(5)}" }

            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "contractNumber" to cleanContractNum,
                    "customerName" to cleanCustomer,
                    "customerPhone" to contract.customerPhone.trim().take(30),
                    "customerNationalId" to contract.customerNationalId.trim().take(30),
                    "productName" to cleanProduct,
                    "totalPrice" to max(0.0, contract.totalPrice),
                    "downPayment" to max(0.0, contract.downPayment),
                    "interestRate" to max(0.0, contract.interestRate),
                    "monthsCount" to contract.monthsCount.coerceIn(1, 120),
                    "monthlyAmount" to max(0.0, contract.monthlyAmount),
                    "paidAmount" to max(0.0, contract.downPayment),
                    "remainingAmount" to max(0.0, contract.remainingAmount),
                    "paidInstallments" to 0,
                    "guarantorName" to cleanGuarantor,
                    "guarantorNationalId" to contract.guarantorNationalId.trim().take(30),
                    "guarantorPhone" to contract.guarantorPhone.trim().take(30),
                    "guarantorAddress" to contract.guarantorAddress.trim().take(200),
                    "guaranteeType" to guaranteeType,
                    "lateFeePercent" to max(0.0, contract.lateFeePercent),
                    "graceDays" to contract.graceDays.coerceAtLeast(0),
                    "clausesAccepted" to true,
                    "status" to status,
                    "contractDateMillis" to nowMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (contract.downPayment > 0.0) {
                val finRef = userDoc(uid).collection("finance_entries").document(newDocId("insdown"))
                batch.set(
                    finRef,
                    mapOf(
                        "kind" to "income",
                        "title" to "مقدم تقسيط ($cleanContractNum) - $cleanCustomer".take(160),
                        "amount" to contract.downPayment,
                        "partyName" to cleanCustomer,
                        "notes" to "$cleanProduct • ضمان: $guaranteeType ($cleanGuarantor)".take(500),
                        "entryDateMillis" to nowMillis,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
        }
    }

    suspend fun collectInstallmentPayment(contract: AaishaInstallmentContract, amountPaid: Double): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("installments").document(sanitizeId(contract.id))
        return executeWithTokenRetry(OperationType.UPDATE, docRef.path) {
            require(amountPaid > 0.0) { "المبلغ المحصل يجب أن يكون أكبر من صفر" }
            val nextPaid = contract.paidAmount + amountPaid
            val nextRemaining = max(0.0, contract.remainingAmount - amountPaid)
            val nextCount = contract.paidInstallments + 1
            val nextStatus = if (nextRemaining <= 0.01) "مكتمل" else "نشط"

            val batch = db.batch()
            batch.update(
                docRef,
                mapOf(
                    "paidAmount" to nextPaid,
                    "remainingAmount" to nextRemaining,
                    "paidInstallments" to nextCount,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val finRef = userDoc(uid).collection("finance_entries").document(newDocId("inspay"))
            batch.set(
                finRef,
                mapOf(
                    "kind" to "income",
                    "title" to "تحصيل قسط #$nextCount (${contract.contractNumber})".take(160),
                    "amount" to amountPaid,
                    "partyName" to contract.customerName.take(120),
                    "notes" to "المتبقي: ${max(0.0, nextRemaining)}".take(500),
                    "entryDateMillis" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }
    }

    suspend fun deleteInstallmentContract(contractId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("installments").document(sanitizeId(contractId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            docRef.delete().await()
        }
    }

    // ------------------------------------------------------------------------
    // Dedicated Protected Returns System
    // ------------------------------------------------------------------------

    suspend fun recordProtectedReturn(
        record: AaishaReturnRecord,
        matchedProduct: AaishaProduct?,
        restockLines: List<Pair<AaishaProduct, Double>> = emptyList()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("returns").document(newDocId("retrec"))
        return executeWithTokenRetry(OperationType.CREATE, docRef.path) {
            val validType = if (record.returnType in AaishaConstants.RETURN_TYPES) record.returnType else "مرتجع عميل"
            val cleanRef = record.invoiceRef.trim().take(60)
            val cleanParty = record.partyName.trim().take(120)
            val cleanItems = record.itemsSummary.trim().take(500)
            val cleanReason = record.reason.trim().take(200)
            require(cleanRef.isNotEmpty() && cleanParty.isNotEmpty() && cleanItems.isNotEmpty() && cleanReason.isNotEmpty()) {
                "يرجى استكمال كافة بيانات وبنود حماية المرتجع"
            }
            require(record.supervisorConfirmed) { "يجب تأكيد بند المراجعة والحماية قبل تسجيل المرتجع" }
            val nowMillis = System.currentTimeMillis()

            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "returnType" to validType,
                    "invoiceRef" to cleanRef,
                    "partyName" to cleanParty,
                    "itemsSummary" to cleanItems,
                    "totalAmount" to max(0.0, record.totalAmount),
                    "reason" to cleanReason,
                    "restockToWarehouse" to record.restockToWarehouse,
                    "supervisorConfirmed" to true,
                    "returnDateMillis" to nowMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val finRef = userDoc(uid).collection("finance_entries").document(newDocId("finret"))
            batch.set(
                finRef,
                mapOf(
                    "kind" to if (validType == "مرتجع مورد") "income" else "return",
                    "title" to "$validType ($cleanRef) - $cleanParty".take(160),
                    "amount" to max(0.0, record.totalAmount),
                    "partyName" to cleanParty,
                    "notes" to "$cleanItems — السبب: $cleanReason".take(500),
                    "entryDateMillis" to nowMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (record.restockToWarehouse) {
                val sign = if (validType == "مرتجع عميل") 1.0 else -1.0
                if (restockLines.isNotEmpty()) {
                    restockLines.forEach { (prod, qty) ->
                        if (prod.id.isNotBlank() && qty > 0.0) {
                            val pRef = userDoc(uid).collection("products").document(sanitizeId(prod.id))
                            val nextQty = max(0.0, prod.quantity + (sign * qty))
                            batch.update(
                                pRef,
                                mapOf(
                                    "quantity" to nextQty,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                } else if (matchedProduct != null && matchedProduct.id.isNotBlank()) {
                    val pRef = userDoc(uid).collection("products").document(sanitizeId(matchedProduct.id))
                    val nextQty = max(0.0, matchedProduct.quantity + sign)
                    batch.update(
                        pRef,
                        mapOf(
                            "quantity" to nextQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
        }
    }

    suspend fun deleteReturnRecord(returnId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("returns").document(sanitizeId(returnId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            docRef.delete().await()
        }
    }

    // ------------------------------------------------------------------------
    // Expenses Management (Linked atomically to Treasury Vaults)
    // ------------------------------------------------------------------------

    suspend fun addExpense(expense: AaishaExpense): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val expRef = userDoc(uid).collection("expenses").document(newDocId("exp"))
        return executeWithTokenRetry(OperationType.CREATE, expRef.path) {
            val cleanTitle = expense.title.trim().take(160)
            require(cleanTitle.isNotEmpty()) { "بيان المصروف مطلوب" }
            require(expense.amount > 0.0) { "قيمة المصروف يجب أن تكون أكبر من صفر" }
            val cleanCat = expense.category.trim().take(60).ifBlank { "أخرى" }
            val validVault = if (expense.vault in AaishaConstants.VAULT_TYPES) expense.vault else AaishaConstants.VAULT_CASH
            val nowMillis = System.currentTimeMillis()

            val batch = db.batch()
            batch.set(
                expRef,
                mapOf(
                    "category" to cleanCat,
                    "title" to cleanTitle,
                    "amount" to expense.amount,
                    "vault" to validVault,
                    "notes" to expense.notes.trim().take(500),
                    "expenseDateMillis" to nowMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val finRef = userDoc(uid).collection("finance_entries").document(newDocId("finexp"))
            batch.set(
                finRef,
                mapOf(
                    "kind" to "expense",
                    "title" to "مصروف ($cleanCat): $cleanTitle".take(160),
                    "amount" to expense.amount,
                    "partyName" to cleanCat,
                    "notes" to expense.notes.trim().take(500),
                    "vault" to validVault,
                    "entryDateMillis" to nowMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("expenses").document(sanitizeId(expenseId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            docRef.delete().await()
        }
    }

    // ------------------------------------------------------------------------
    // Admin Users & Granular Permissions
    // ------------------------------------------------------------------------

    suspend fun saveAdminUser(admin: AaishaAdminUser, isEdit: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docId = if (isEdit && admin.id.isNotBlank()) sanitizeId(admin.id) else newDocId("adm")
        val docRef = userDoc(uid).collection("admin_users").document(docId)
        return executeWithTokenRetry(if (isEdit) OperationType.UPDATE else OperationType.CREATE, docRef.path) {
            val cleanUser = admin.username.trim().take(60)
            val cleanName = admin.displayName.trim().take(100)
            val cleanPass = admin.pinOrPass.trim().take(80)
            require(cleanUser.isNotEmpty() && cleanName.isNotEmpty() && cleanPass.isNotEmpty()) {
                "يرجى إدخال اسم المستخدم والاسم الظاهر وكلمة المرور"
            }
            val map = mutableMapOf<String, Any>(
                "username" to cleanUser,
                "displayName" to cleanName,
                "pinOrPass" to cleanPass,
                "canLogin" to admin.canLogin,
                "canAccessSettings" to (admin.fullControl || admin.canAccessSettings),
                "canAccessSuppliers" to (admin.fullControl || admin.canAccessSuppliers),
                "fullControl" to admin.fullControl,
                "isActive" to admin.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isEdit) {
                docRef.update(map).await()
            } else {
                map["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(map).await()
            }
        }
    }

    suspend fun deleteAdminUser(adminId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val docRef = userDoc(uid).collection("admin_users").document(sanitizeId(adminId))
        return executeWithTokenRetry(OperationType.DELETE, docRef.path) {
            docRef.delete().await()
        }
    }

    // ------------------------------------------------------------------------
    // Stocktaking Audit & Excel Batch Import
    // ------------------------------------------------------------------------

    suspend fun applyStocktakingAudit(adjustments: List<Pair<AaishaProduct, Double>>): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid/products"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            if (adjustments.isEmpty()) return@executeWithTokenRetry 0
            var updated = 0
            for (chunk in adjustments.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { (prod, countedQty) ->
                    val ref = userDoc(uid).collection("products").document(sanitizeId(prod.id))
                    batch.update(
                        ref,
                        mapOf(
                            "quantity" to max(0.0, countedQty),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    updated++
                }
                batch.commit().await()
            }
            updated
        }
    }

    suspend fun bulkUpdateProducts(products: List<AaishaProduct>): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid/products"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            val valid = products.filter { it.id.isNotBlank() && it.name.trim().isNotEmpty() }
            if (valid.isEmpty()) return@executeWithTokenRetry 0
            var updated = 0
            for (chunk in valid.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { prod ->
                    val ref = userDoc(uid).collection("products").document(sanitizeId(prod.id))
                    batch.update(ref, prod.toUpdateMap())
                    updated++
                }
                batch.commit().await()
            }
            updated
        }
    }

    suspend fun importProductsBatch(items: List<AaishaProduct>): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid/products"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            val validItems = items.filter { it.name.trim().isNotEmpty() }
            if (validItems.isEmpty()) return@executeWithTokenRetry 0
            var count = 0
            val baseMillis = System.currentTimeMillis()
            for (chunk in validItems.chunked(400)) {
                val batch = db.batch()
                chunk.forEachIndexed { idx, prod ->
                    val docRef = userDoc(uid).collection("products").document(newDocId("p"))
                    val fallbackSku = "IMP-${(baseMillis % 100000L)}-${count + idx}"
                    batch.set(docRef, prod.toCreateMap(fallbackSku = fallbackSku))
                    count++
                }
                batch.commit().await()
            }
            count
        }
    }

    suspend fun importCustomersBatch(items: List<AaishaCustomer>): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid/customers"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            val validItems = items.filter { it.name.trim().isNotEmpty() }
            if (validItems.isEmpty()) return@executeWithTokenRetry 0
            val existingSnap = userDoc(uid).collection("customers").get().await()
            val codesTracker = existingSnap.documents.mapNotNull { it.getString("code") }.toMutableList()
            var count = 0
            for (chunk in validItems.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { cust ->
                    val autoCode = com.example.data.model.AaishaCodeSequence.nextSequentialCode(codesTracker, 1001)
                    codesTracker.add(autoCode)
                    val docRef = userDoc(uid).collection("customers").document(newDocId("cust"))
                    val pricing = if (cust.pricingType in AaishaConstants.PRICING_TYPES) cust.pricingType else "قطاعي"
                    batch.set(
                        docRef,
                        mapOf(
                            "code" to autoCode,
                            "name" to cust.name.trim().take(120),
                            "phone" to cust.phone.trim().take(30),
                            "pricingType" to pricing,
                            "openingBalance" to max(0.0, cust.openingBalance),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    count++
                }
                batch.commit().await()
            }
            count
        }
    }

    suspend fun importSuppliersBatch(items: List<AaishaSupplier>): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية."))
        val path = "users/$uid/suppliers"
        return executeWithTokenRetry(OperationType.WRITE, path) {
            val validItems = items.filter { it.name.trim().isNotEmpty() }
            if (validItems.isEmpty()) return@executeWithTokenRetry 0
            val existingSnap = userDoc(uid).collection("suppliers").get().await()
            val codesTracker = existingSnap.documents.mapNotNull { it.getString("code") }.toMutableList()
            var count = 0
            for (chunk in validItems.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { sup ->
                    val autoCode = com.example.data.model.AaishaCodeSequence.nextSequentialCode(codesTracker, 1001)
                    codesTracker.add(autoCode)
                    val docRef = userDoc(uid).collection("suppliers").document(newDocId("sup"))
                    batch.set(docRef, sup.toCreateMap(assignedCode = autoCode))
                    count++
                }
                batch.commit().await()
            }
            count
        }
    }
}


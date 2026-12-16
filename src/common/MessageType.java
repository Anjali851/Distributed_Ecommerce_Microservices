package common;

public enum MessageType {
    // Client -> Gateway -> Catalog
    GET_CATALOG,
    SEARCH_PRODUCT,
    GET_PRODUCT_DETAILS,
    GET_PRODUCT_REVIEWS,
    ADD_PRODUCT_REVIEW,
    GET_HASH_RING,
    
    // Client -> Gateway -> Order
    ADD_TO_CART,
    VIEW_CART,
    REMOVE_FROM_CART,
    CLEAR_CART,
    CHECKOUT,
    VIEW_ORDERS,
    TOGGLE_WISHLIST,
    GET_WISHLIST,
    APPLY_COUPON,
    GET_ORDER_TRACKING,

    // Client -> Gateway -> Payment
    GET_WALLET_BALANCE,
    ADD_WALLET_FUNDS,

    // Two-Phase Commit (2PC) Protocol Messages between Coordinator (Order) and Participants (Catalog, Payment)
    TWO_PC_PREPARE_STOCK,
    TWO_PC_PREPARE_PAYMENT,
    TWO_PC_COMMIT,
    TWO_PC_ROLLBACK,

    // Seller / Vendor Management Messages
    SELLER_GET_PRODUCTS,
    SELLER_ADD_PRODUCT,
    SELLER_UPDATE_STOCK,
    SELLER_GET_FINANCES,
    SELLER_DISPATCH_ORDER,

    // Authentication & RBAC Messages
    AUTH_LOGIN,
    AUTH_REGISTER,

    // Service responses
    RESPONSE_SUCCESS,
    RESPONSE_ERROR,
    HEARTBEAT
}

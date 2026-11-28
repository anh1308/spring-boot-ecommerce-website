package com.fpoly.java5.controllers;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.fpoly.java5.beans.CartItem;
import com.fpoly.java5.entities.ProductEntity;
import com.fpoly.java5.services.CartService;
import com.fpoly.java5.services.ProductDataService;

@Controller
@RequestMapping("/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @Autowired
    private ProductDataService productDataService;

    // Ngưỡng miễn phí vận chuyển
    private static final int FREE_SHIPPING_THRESHOLD = 500000;
    private static final int SHIPPING_FEE = 30000;

    // Xem trang giỏ hàng
    @GetMapping({"", "/view"})
    public String viewCart(Model model, HttpSession session) {
        if (session.getAttribute("userObj") == null) {
            session.setAttribute("authError", "Vui lòng đăng nhập để xem giỏ hàng!");
            session.setAttribute("SECURITY_REDIRECT_URL", "/cart/view");
            return "redirect:/account/login";
        }

        List<CartItem> items = cartService.getItems();
        for (CartItem item : items) {
            if (item.getProduct() != null) {
                ProductEntity currentProduct = productDataService.getById(item.getProduct().getId());
                if (currentProduct != null) {
                    item.setProduct(currentProduct);
                    int sizeStock = productDataService.getSizeStock(currentProduct.getId(), item.getSize());
                    item.setSizeStock(sizeStock);
                }
            }
        }
        int subtotal = cartService.getTotalAmount();
        boolean isFreeShipping = subtotal >= FREE_SHIPPING_THRESHOLD || items.isEmpty();
        int shippingFee = isFreeShipping ? 0 : SHIPPING_FEE;
        int grandTotal = subtotal + shippingFee;

        // Tổng số sản phẩm trong giỏ
        int totalItems = cartService.getCount();

        // Tiến trình miễn phí vận chuyển (%)
        int freeShipProgress = (int) Math.min(100, (subtotal * 100.0 / FREE_SHIPPING_THRESHOLD));
        int amountToFreeShip = Math.max(0, FREE_SHIPPING_THRESHOLD - subtotal);

        // Tổng tiền tiết kiệm (oldPrice - price)
        int totalSavings = 0;
        for (CartItem item : items) {
            if (item.getProduct().getOldPrice() != null && item.getProduct().getPrice() != null && item.getProduct().getOldPrice() > item.getProduct().getPrice()) {
                totalSavings += (int) ((item.getProduct().getOldPrice() - item.getProduct().getPrice()) * item.getQuantity());
            }
        }

        model.addAttribute("cartItems", items);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("shippingFee", shippingFee);
        model.addAttribute("totalAmount", grandTotal);
        model.addAttribute("totalItems", totalItems);
        model.addAttribute("freeShipProgress", freeShipProgress);
        model.addAttribute("amountToFreeShip", amountToFreeShip);
        model.addAttribute("isFreeShipping", isFreeShipping);
        model.addAttribute("totalSavings", totalSavings);

        return "cart/view";
    }

    // Thêm sản phẩm vào giỏ hàng
    @RequestMapping("/add")
    public String addToCart(
            @RequestParam("id") Integer productId,
            @RequestParam(value = "quantity", defaultValue = "1") int quantity,
            @RequestParam(value = "size", required = false, defaultValue = "L") String size,
            @RequestParam(value = "color", required = false, defaultValue = "Tiêu chuẩn") String color,
            @RequestParam(value = "buyNow", defaultValue = "false") boolean buyNow,
            HttpServletRequest request,
            HttpSession session,
            RedirectAttributes ra) {

        ProductEntity product = productDataService.getById(productId);
        if (product == null) {
            ra.addFlashAttribute("cartMessage", "Không tìm thấy sản phẩm!");
            ra.addFlashAttribute("cartMessageType", "danger");
            return "redirect:/home";
        }

        // Kiểm tra tồn kho của đúng size đã chọn qua Service
        int availableQuantity = productDataService.getSizeStock(productId, size);

        int existingCartQuantity = 0;
        if (!buyNow && session.getAttribute("userObj") != null) {
            final String targetSize = size != null ? size.trim() : "L";
            existingCartQuantity = cartService.getItems().stream()
                    .filter(item -> item.getProduct() != null && item.getProduct().getId().equals(productId)
                            && targetSize.equalsIgnoreCase(item.getSize()))
                    .mapToInt(CartItem::getQuantity)
                    .sum();
        }
        if (quantity < 1 || !Boolean.TRUE.equals(product.getIsActive())
                || availableQuantity < existingCartQuantity + quantity) {
            String sizeText = (size != null && !size.isBlank()) ? " (Size " + size + ")" : "";
            ra.addFlashAttribute("cartMessage", availableQuantity <= 0
                    ? "Sản phẩm \"" + product.getName() + "\"" + sizeText + " đã hết hàng."
                    : "Sản phẩm \"" + product.getName() + "\"" + sizeText + " trong kho chỉ còn " + availableQuantity + " sản phẩm. Bạn không thể thêm quá số lượng này!");
            ra.addFlashAttribute("cartMessageType", "warning");
            String referer = request.getHeader("Referer");
            return referer != null && !referer.isBlank() ? "redirect:" + referer : "redirect:/product/list";
        }

        if (session.getAttribute("userObj") == null) {
            String referer = request.getHeader("Referer");
            if (buyNow) {
                CartItem buyNowItem = new CartItem(product, quantity, size != null ? size : "L", color != null ? color : "Tiêu chuẩn");
                session.setAttribute("CHECKOUT_ITEMS", List.of(buyNowItem));
                session.setAttribute("IS_BUY_NOW", true);
                session.setAttribute("SECURITY_REDIRECT_URL", "/order/checkout");
            } else if (referer != null && !referer.isBlank()) {
                session.setAttribute("SECURITY_REDIRECT_URL", referer);
            } else {
                session.setAttribute("SECURITY_REDIRECT_URL", "/home");
            }
            session.setAttribute("authError", "Vui lòng đăng nhập để tiếp tục mua sắm!");
            return "redirect:/account/login";
        }

        if (buyNow) {
            // MUA NGAY: Chỉ thanh toán duy nhất 1 sản phẩm này, không gộp với giỏ hàng hiện tại
            CartItem buyNowItem = new CartItem(product, quantity, size != null ? size : "L", color != null ? color : "Tiêu chuẩn");
            session.setAttribute("CHECKOUT_ITEMS", List.of(buyNowItem));
            session.setAttribute("IS_BUY_NOW", true);
            return "redirect:/order/checkout";
        }

        // Thêm vào giỏ hàng thông thường (tách biệt theo từng size)
        cartService.add(product, quantity, size, color);
        ra.addFlashAttribute("cartMessage", "Đã thêm \"" + product.getName() + "\" vào giỏ hàng thành công!");
        ra.addFlashAttribute("cartMessageType", "success");

        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            return "redirect:" + referer;
        }

        return "redirect:/home";
    }

    // Cập nhật số lượng theo từng biến thể (Sản phẩm + Size)
    @PostMapping("/update")
    public String updateQuantity(
            @RequestParam(value = "key", required = false) String key,
            @RequestParam(value = "id", required = false) Integer productId,
            @RequestParam(value = "size", required = false) String size,
            @RequestParam("quantity") int quantity,
            HttpSession session,
            RedirectAttributes ra) {
        if (session.getAttribute("userObj") == null) {
            session.setAttribute("authError", "Vui lòng đăng nhập để thao tác giỏ hàng!");
            session.setAttribute("SECURITY_REDIRECT_URL", "/cart/view");
            return "redirect:/account/login";
        }

        String itemKey = key;
        if (itemKey == null || itemKey.isBlank()) {
            if (productId != null) {
                itemKey = cartService.makeKey(productId, size);
            }
        }

        CartItem currentItem = itemKey != null ? cartService.getCartMap().get(itemKey) : null;
        if (currentItem == null && productId != null) {
            currentItem = cartService.getItems().stream()
                    .filter(ci -> ci.getProduct() != null && ci.getProduct().getId().equals(productId))
                    .findFirst().orElse(null);
            if (currentItem != null) {
                itemKey = currentItem.getKey();
            }
        }

        if (quantity > 0 && currentItem != null) {
            ProductEntity product = currentItem.getProduct();
            int currentProductId = product.getId();
            String sizeName = currentItem.getSize();
            int availableQuantity = productDataService.getSizeStock(currentProductId, sizeName);

            if (product == null || !Boolean.TRUE.equals(product.getIsActive()) || quantity > availableQuantity) {
                String sizeText = (sizeName != null && !sizeName.isBlank()) ? " (Size " + sizeName + ")" : "";
                ra.addFlashAttribute("cartMessage", availableQuantity <= 0
                        ? "Sản phẩm" + sizeText + " đã hết hàng."
                        : "Sản phẩm" + sizeText + " trong kho hiện chỉ còn " + availableQuantity + " sản phẩm.");
                ra.addFlashAttribute("cartMessageType", "warning");
                return "redirect:/cart/view";
            }
        }

        if (itemKey != null) {
            cartService.update(itemKey, quantity);
        } else if (productId != null) {
            cartService.update(productId, quantity);
        }

        if (quantity <= 0) {
            ra.addFlashAttribute("cartMessage", "Đã xóa sản phẩm khỏi giỏ hàng.");
            ra.addFlashAttribute("cartMessageType", "info");
        }
        return "redirect:/cart/view";
    }

    // Xóa một món hàng khỏi giỏ (hỗ trợ xóa theo key biến thể hoặc theo id)
    @GetMapping({"/remove/{key}", "/remove"})
    public String removeItem(
            @PathVariable(value = "key", required = false) String pathKey,
            @RequestParam(value = "key", required = false) String paramKey,
            @RequestParam(value = "id", required = false) Integer productId,
            @RequestParam(value = "size", required = false) String size,
            HttpSession session, 
            RedirectAttributes ra) {
        if (session.getAttribute("userObj") == null) {
            session.setAttribute("authError", "Vui lòng đăng nhập để thao tác giỏ hàng!");
            session.setAttribute("SECURITY_REDIRECT_URL", "/cart/view");
            return "redirect:/account/login";
        }

        String itemKey = (pathKey != null && !pathKey.isBlank()) ? pathKey : paramKey;
        if (itemKey == null && productId != null) {
            itemKey = cartService.makeKey(productId, size);
        }

        if (itemKey != null && cartService.getCartMap().containsKey(itemKey)) {
            cartService.remove(itemKey);
        } else if (productId != null) {
            cartService.remove(productId);
        }

        ra.addFlashAttribute("cartMessage", "Đã xóa sản phẩm khỏi giỏ hàng.");
        ra.addFlashAttribute("cartMessageType", "warning");
        return "redirect:/cart/view";
    }

    // Xóa trắng giỏ hàng
    @GetMapping("/clear")
    public String clearCart(HttpSession session, RedirectAttributes ra) {
        if (session.getAttribute("userObj") == null) {
            session.setAttribute("authError", "Vui lòng đăng nhập để thao tác giỏ hàng!");
            session.setAttribute("SECURITY_REDIRECT_URL", "/cart/view");
            return "redirect:/account/login";
        }
        cartService.clear();
        ra.addFlashAttribute("cartMessage", "Đã xóa toàn bộ giỏ hàng!");
        ra.addFlashAttribute("cartMessageType", "warning");
        return "redirect:/cart/view";
    }
}

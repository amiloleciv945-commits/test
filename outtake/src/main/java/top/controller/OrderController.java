package top.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import top.common.BaseContext;
import top.common.R;
import top.dto.OrderStatusDto;
import top.dto.OrdersDto;
import top.entity.OrderDetail;
import top.entity.Orders;
import top.entity.ShoppingCart;
import top.service.OrderDetailService;
import top.service.OrdersService;
import top.service.ShoppingCartService;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 订单管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/order")
public class OrderController {

    @Autowired
    private OrdersService ordersService;

    @Autowired
    private OrderDetailService orderDetailService;

    @Autowired
    private ShoppingCartService shoppingCartService;

    /**
     * 用户下单
     */
    @PostMapping("/submit")
    public R<String> submitOrder(@RequestBody Orders orders) {
        return ordersService.submitOrder(orders);
    }

    /**
     * 后台查询订单明细
     */
    @GetMapping("/page")
    public R<Page<Orders>> page(int page, int pageSize, String number,
                                @DateTimeFormat(pattern = "yyyy-mm-dd HH:mm:ss") Date beginTime,
                                @DateTimeFormat(pattern = "yyyy-mm-dd HH:mm:ss") Date endTime) {
        return R.success(ordersService.pageOrders(page, pageSize, number, beginTime, endTime));
    }

    /**
     * 【关键修复】用户端查询自己的订单 (解决手机端个人中心404)
     * 之前这个方法在 OrderDetailController 里，现在搬回来。
     */
    @GetMapping("/userPage")
    public R<Page> userPage(int page, int pageSize) {
        // 1. 构造分页构造器
        Page<Orders> pageInfo = new Page<>(page, pageSize);
        Page<OrdersDto> pageDto = new Page<>(page, pageSize);

        // 2. 构造条件：查询当前用户的订单，并按时间倒序
        LambdaQueryWrapper<Orders> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Orders::getUserId, BaseContext.getCurrentId());
        queryWrapper.orderByDesc(Orders::getOrderTime);

        // 3. 执行查询
        ordersService.page(pageInfo, queryWrapper);

        // 4. 对象拷贝 (Orders -> OrdersDto)
        BeanUtils.copyProperties(pageInfo, pageDto, "records");

        List<Orders> records = pageInfo.getRecords();
        List<OrdersDto> list = records.stream().map((item) -> {
            OrdersDto ordersDto = new OrdersDto();
            BeanUtils.copyProperties(item, ordersDto);

            // 获取订单ID
            Long orderId = item.getId();

            // 根据订单ID查询明细 (为了在列表显示图片和菜名)
            LambdaQueryWrapper<OrderDetail> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(OrderDetail::getOrderId, orderId);
            List<OrderDetail> orderDetailList = orderDetailService.list(wrapper);

            ordersDto.setOrderDetails(orderDetailList);
            return ordersDto;
        }).collect(Collectors.toList());

        pageDto.setRecords(list);
        return R.success(pageDto);
    }

    /**
     * 修改订单状态
     */
    @PostMapping("/changeStatus")
    public R<String> changeOrder(@RequestBody OrderStatusDto orderStatusDto) {
        Orders orders = ordersService.getById(orderStatusDto.getId());
        if(orders != null){
            orders.setStatus(orderStatusDto.getStatus());
            ordersService.updateById(orders);
            return R.success("操作成功");
        }
        return R.error("订单不存在");
    }

    /**
     * 再来一单
     */
    @PostMapping("/again")
    public R<String> again(@RequestBody Map<String, String> map) {
        String ids = map.get("id");
        long id = Long.parseLong(ids);

        LambdaQueryWrapper<OrderDetail> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(OrderDetail::getOrderId, id);
        List<OrderDetail> detailList = orderDetailService.list(queryWrapper);

        Long userId = BaseContext.getCurrentId();
        LambdaQueryWrapper<ShoppingCart> cartWrapper = new LambdaQueryWrapper<>();
        cartWrapper.eq(ShoppingCart::getUserId, userId);
        shoppingCartService.remove(cartWrapper);

        List<ShoppingCart> shoppingCartList = detailList.stream().map((item) -> {
            ShoppingCart shoppingCart = new ShoppingCart();
            shoppingCart.setUserId(userId);
            shoppingCart.setImage(item.getImage());
            shoppingCart.setDishId(item.getDishId());
            shoppingCart.setSetmealId(item.getSetmealId());
            shoppingCart.setName(item.getName());
            shoppingCart.setDishFlavor(item.getDishFlavor());
            shoppingCart.setNumber(item.getNumber());
            shoppingCart.setAmount(item.getAmount());
            shoppingCart.setCreateTime(java.time.LocalDateTime.now());
            return shoppingCart;
        }).collect(Collectors.toList());

        shoppingCartService.saveBatch(shoppingCartList);
        return R.success("再来一单成功");
    }
}
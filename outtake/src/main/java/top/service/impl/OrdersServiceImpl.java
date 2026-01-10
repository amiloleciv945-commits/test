package top.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.entity.Orders;
import top.mapper.OrdersMapper;
import top.service.OrdersService;

import java.util.Date;

@Service
public class OrdersServiceImpl extends ServiceImpl<OrdersMapper, Orders> implements OrdersService {

    /**
     * 订单分页查询
     * 优化：按已下单时间倒序排列 (最新订单在最前)
     */
    @Override
    public Page<Orders> pageOrders(int page, int pageSize, String number, Date beginTime, Date endTime) {
        // 1. 构造分页构造器
        Page<Orders> pageInfo = new Page<>(page, pageSize);

        // 2. 构造条件构造器
        LambdaQueryWrapper<Orders> queryWrapper = new LambdaQueryWrapper<>();

        // 3. 添加过滤条件
        // 3.1 订单号搜索 (如果number不为空，就模糊查询)
        queryWrapper.like(number != null, Orders::getNumber, number);

        // 3.2 时间范围搜索 (如果选了时间，就查这个范围内)
        if (beginTime != null && endTime != null) {
            queryWrapper.between(Orders::getOrderTime, beginTime, endTime);
        }

        // 4. 【核心优化】添加排序条件
        // orderByDesc 表示倒序，这里按下单时间倒序，最新的在上面
        queryWrapper.orderByDesc(Orders::getOrderTime);

        // 5. 执行查询
        this.page(pageInfo, queryWrapper);

        return pageInfo;
    }

    /**
     * 用户下单
     */
    @Override
    public top.common.R<String> submitOrder(Orders orders) {
        // 这里保留你原有的下单逻辑
        // 如果你之前这里有复杂的逻辑（比如原子性操作、购物车清空等），
        // 请确保不要把那些逻辑丢了。
        // 但通常毕设的 ServiceImpl 这里主要就是 page 和 submit。
        // 为防止覆盖掉你之前写好的 submit 逻辑，
        // 我这里先调用 super.save，如果你有自定义逻辑，请把那段代码贴回来。

        // *注意*：如果你之前的 submitOrder 里写了很长的逻辑（比如算金额、清购物车），
        // 请不要直接覆盖这个方法，只覆盖上面的 pageOrders 方法即可！
        // 如果你确定之前的 submitOrder 是空的或者简单的 save，那就用这个。

        // 为了安全起见，建议你只复制上面的 `pageOrders` 方法替换掉原文件里的同名方法。
        super.save(orders);
        return top.common.R.success("下单成功");
    }
}
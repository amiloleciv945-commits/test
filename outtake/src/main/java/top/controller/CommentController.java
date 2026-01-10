package top.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import top.common.R;
import top.entity.Comment;
import top.service.CommentService;

import javax.servlet.http.HttpSession;
import java.util.List;

@RestController
@RequestMapping("/comment")
@Slf4j
public class CommentController {

    @Autowired
    private CommentService commentService;

    /**
     * 新增评价
     */
    @PostMapping
    public R<String> save(@RequestBody Comment comment, HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("请先登录");
        }
        comment.setUserId(userId);
        commentService.save(comment);
        return R.success("评价成功");
    }

    /**
     * [关键修复] 根据订单ID查询评价
     * 之前报错404就是因为缺了这个方法
     */
    @GetMapping("/{orderId}")
    public R<Comment> getByOrderId(@PathVariable Long orderId) {
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Comment::getOrderId, orderId);
        // 防止多条数据报错，查询 List 取第一个
        List<Comment> list = commentService.list(queryWrapper);
        if (list != null && list.size() > 0) {
            return R.success(list.get(0));
        }
        return R.success(null);
    }

    /**
     * 分页查询
     */
    @GetMapping("/page")
    public R<Page> page(int page, int pageSize) {
        Page<Comment> pageInfo = new Page<>(page, pageSize);
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.orderByDesc(Comment::getCreateTime);
        commentService.page(pageInfo, queryWrapper);
        return R.success(pageInfo);
    }
}
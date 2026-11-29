package vhu.edu.vn.data;

import android.content.Context;
import dagger.hilt.android.qualifiers.ApplicationContext;
import javax.inject.Inject;
import javax.inject.Singleton;
import vhu.edu.vn.data.repository.*;
import vhu.edu.vn.database.DatabaseHelper;

/** Application-scoped entry to persistence. Call only from a background worker. */
@Singleton
public final class AppRepository {
    public final CartRepository cart;
    public final OrderRepository orders;
    public final DrinkRepository drinks;
    public final UserRepository users;
    public final CategoryRepository categories;
    public final ToppingRepository toppings;
    public final FavoriteRepository favorites;
    public final VoucherRepository vouchers;
    @Inject public AppRepository(@ApplicationContext Context context) {
        this(DatabaseHelper.getInstance(context));
    }
    public AppRepository(DatabaseHelper helper) {
        cart=new CartRepository(helper); orders=new OrderRepository(helper); drinks=new DrinkRepository(helper);
        users=new UserRepository(helper); categories=new CategoryRepository(helper);
        toppings=new ToppingRepository(helper); favorites=new FavoriteRepository(helper);
        vouchers=new VoucherRepository(helper);
    }
}

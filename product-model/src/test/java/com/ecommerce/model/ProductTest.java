package com.ecommerce.model;

import com.ecommerce.model.exception.BusinessRuleException;
import com.ecommerce.model.valueobjects.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class ProductTest {

    private static final VatRate VAT_23 = VatRate.of("0.23");
    private static final VatRate VAT_8 = VatRate.of("0.08");

    // produkt konfigurowalny
    private ProductOptionValue ram16;
    private ProductOptionValue ram32;
    private ProductOptionValue disk1Tb;
    private Product laptop;

    // produkt z wariantami
    private ProductOptionValue black;
    private ProductOptionValue white;
    private ProductOptionValue gb128;
    private ProductOptionValue gb256;
    private ProductVariant black128;
    private Product smartphone;

    @BeforeEach
    void setUp() {
        ram16 = optionValue("16 GB", "0.00", true);
        ram32 = optionValue("32 GB", "800.00", false);
        disk1Tb = optionValue("1 TB", "400.00", false);
        laptop = Product.configurable(
                new ProductName("Laptop Pro 14"), grossPrice("4999.99", VAT_23), new Category(1L, "Laptopy"));
        laptop.addOption(new ProductOption(null, "RAM", true, List.of(ram16, ram32)));
        laptop.addOption(new ProductOption(null, "Dysk", false, List.of(disk1Tb)));

        black = optionValue("Czarny", "0.00", false);
        white = optionValue("Biały", "0.00", false);
        gb128 = optionValue("128 GB", "0.00", false);
        gb256 = optionValue("256 GB", "0.00", false);
        smartphone = Product.standard(
                new ProductName("Smartfon X"), grossPrice("2999.00", VAT_23), new Category(2L, "Smartfony"));
        smartphone.addOption(new ProductOption(null, "Kolor", true, List.of(black, white)));
        smartphone.addOption(new ProductOption(null, "Pamięć", true, List.of(gb128, gb256)));
        black128 = variant("PHONE-BLK-128", "2999.00", VAT_23, black, gb128);
        smartphone.addVariant(black128);
        smartphone.addVariant(variant("PHONE-BLK-256", "3499.00", VAT_23, black, gb256));
    }


    @Test
    void givenStandardProductWithoutVariants_whenCalculatePrice_thenReturnsBasePrice() {
        // given
        Product mouse = Product.standard(
                new ProductName("Mysz"), grossPrice("99.99", VAT_23), new Category(3L, "Akcesoria"));

        // when
        ProductPrice price = mouse.calculatePrice(List.of());

        // then
        assertThat(price.gross().value()).isEqualByComparingTo("99.99");
    }

    @Test
    void givenConfigurableProductWithSelectedOptions_whenCalculatePrice_thenAddsGrossDeltasAndCalculatesNetFromSum() {
        // when
        ProductPrice price = laptop.calculatePrice(List.of(ram32, disk1Tb));

        // then
        assertThat(price.gross().value()).isEqualByComparingTo("6199.99");
        assertThat(price.net().value()).isEqualByComparingTo("5040.64");
    }

    @Test
    void givenConfigurableProductWithoutSelection_whenCalculatePrice_thenUsesDefaultOfRequiredOption() {
        // when
        ProductPrice price = laptop.calculatePrice(List.of());

        // then
        assertThat(price.gross().value()).isEqualByComparingTo("4999.99");
    }

    @Test
    void givenRequiredOptionWithoutDefault_whenCalculatePriceWithoutIt_thenThrowsBusinessRule() {
        // given
        laptop.addOption(new ProductOption(null, "Kolor", true, List.of(optionValue("Srebrny", "0.00", false))));

        // when
        Throwable thrown = catchThrowable(() -> laptop.calculatePrice(List.of(ram32)));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void givenTwoValuesOfSameOption_whenCalculatePrice_thenThrowsBusinessRule() {
        // when
        Throwable thrown = catchThrowable(() -> laptop.calculatePrice(List.of(ram16, ram32)));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void givenValueOfOtherProduct_whenCalculatePrice_thenThrowsBusinessRule() {
        // when
        Throwable thrown = catchThrowable(() -> laptop.calculatePrice(List.of(black)));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void givenProductWithVariants_whenCalculatePriceForCombination_thenReturnsVariantPrice() {
        // when
        ProductPrice price = smartphone.calculatePrice(List.of(black, gb256));

        // then
        assertThat(price.gross().value()).isEqualByComparingTo("3499.00");
    }

    @Test
    void givenSelectionInDifferentOrder_whenCalculatePrice_thenFindsSameVariant() {
        // when
        ProductPrice price = smartphone.calculatePrice(List.of(gb256, black));

        // then
        assertThat(price.gross().value()).isEqualByComparingTo("3499.00");
    }

    @Test
    void givenCombinationWithoutVariant_whenCalculatePrice_thenThrowsBusinessRule() {
        // when
        Throwable thrown = catchThrowable(() -> smartphone.calculatePrice(List.of(white, gb128)));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }


    @Test
    void givenConfigurableProduct_whenChangeVatRate_thenKeepsGrossAndRecalculatesNetOfBaseAndDeltas() {
        // when
        laptop.changeVatRate(VAT_8);

        // then
        assertThat(laptop.getVatRate()).isEqualTo(VAT_8);
        assertThat(laptop.getBasePrice().gross().value()).isEqualByComparingTo("4999.99");
        assertThat(laptop.getBasePrice().net().value()).isEqualByComparingTo("4629.62");
        assertThat(ram32.getPriceDelta().gross()).isEqualByComparingTo("800.00");
        assertThat(ram32.getPriceDelta().net()).isEqualByComparingTo("740.74");
    }

    @Test
    void givenProductWithVariants_whenChangeVatRate_thenVariantsKeepGrossAndRecalculateNet() {
        // when
        smartphone.changeVatRate(VAT_8);

        // then
        assertThat(black128.getPrice().vatRate()).isEqualTo(VAT_8);
        assertThat(black128.getPrice().gross().value()).isEqualByComparingTo("2999.00");
        assertThat(black128.getPrice().net().value()).isEqualByComparingTo("2776.85");
    }


    @Test
    void givenNewCombination_whenAddVariant_thenVariantIsAdded() {
        // when
        smartphone.addVariant(variant("PHONE-WHT-128", "2999.00", VAT_23, white, gb128));

        // then
        assertThat(smartphone.getVariants()).hasSize(3);
    }

    @Test
    void givenConfigurableProduct_whenAddVariant_thenThrowsBusinessRule() {
        // given
        ProductVariant variant = variant("LAPTOP-32GB", "5799.99", VAT_23, ram32);

        // when
        Throwable thrown = catchThrowable(() -> laptop.addVariant(variant));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
        assertThat(laptop.getVariants()).isEmpty();
    }

    @Test
    void givenVariantWithDifferentVatRate_whenAddVariant_thenThrowsBusinessRule() {
        // given
        ProductVariant variant = variant("PHONE-WHT-128", "2999.00", VAT_8, white, gb128);

        // when
        Throwable thrown = catchThrowable(() -> smartphone.addVariant(variant));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
        assertThat(smartphone.getVariants()).hasSize(2);
    }

    @Test
    void givenExistingCombination_whenAddVariant_thenThrowsBusinessRule() {
        // given
        ProductVariant duplicate = variant("PHONE-BLK-128-B", "2999.00", VAT_23, black, gb128);

        // when
        Throwable thrown = catchThrowable(() -> smartphone.addVariant(duplicate));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void givenExistingSku_whenAddVariant_thenThrowsBusinessRule() {
        // given
        ProductVariant sameSku = variant("PHONE-BLK-128", "2999.00", VAT_23, white, gb128);

        // when
        Throwable thrown = catchThrowable(() -> smartphone.addVariant(sameSku));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void givenTwoValuesOfSameOption_whenAddVariant_thenThrowsBusinessRule() {
        // given
        ProductVariant twoColors = variant("PHONE-BW-128", "2999.00", VAT_23, black, white, gb128);

        // when
        Throwable thrown = catchThrowable(() -> smartphone.addVariant(twoColors));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void givenValueOfOtherProduct_whenAddVariant_thenThrowsBusinessRule() {
        // given
        ProductVariant foreignValue = variant("PHONE-RAM", "2999.00", VAT_23, ram32);

        // when
        Throwable thrown = catchThrowable(() -> smartphone.addVariant(foreignValue));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }


    @Test
    void givenOptionWithExistingName_whenAddOption_thenThrowsBusinessRule() {
        // given
        ProductOption sameName = new ProductOption(null, "Kolor", false, List.of(optionValue("Zielony", "0.00", false)));

        // when
        Throwable thrown = catchThrowable(() -> smartphone.addOption(sameName));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void givenOptionUsedByVariant_whenRemoveOption_thenThrowsBusinessRule() {
        // given
        ProductOption color = smartphone.getOptions().get(0);

        // when
        Throwable thrown = catchThrowable(() -> smartphone.removeOption(color));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
        assertThat(smartphone.getOptions()).contains(color);
    }

    @Test
    void givenValueUsedByVariant_whenRemoveOptionValue_thenThrowsBusinessRule() {
        // given
        ProductOption color = smartphone.getOptions().get(0);

        // when
        Throwable thrown = catchThrowable(() -> smartphone.removeOptionValue(color, black));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void givenValueNotUsedByAnyVariant_whenRemoveOptionValue_thenValueIsRemoved() {
        // given
        ProductOption color = smartphone.getOptions().get(0);

        // when
        smartphone.removeOptionValue(color, white);

        // then
        assertThat(color.getValues()).doesNotContain(white);
    }

    @Test
    void givenAttributeWithExistingName_whenAddAttribute_thenThrowsBusinessRule() {
        // given
        smartphone.addAttribute(new ProductAttribute(null, "Ekran", "6,1 cala"));

        // when
        Throwable thrown = catchThrowable(() ->
                smartphone.addAttribute(new ProductAttribute(null, "Ekran", "6,7 cala")));

        // then
        assertThat(thrown).isInstanceOf(BusinessRuleException.class);
    }


    @Test
    void givenProduct_whenModifyVariantsListFromOutside_thenThrowsUnsupportedOperation() {
        // when
        Throwable thrown = catchThrowable(() -> smartphone.getVariants().add(black128));

        // then
        assertThat(thrown).isInstanceOf(UnsupportedOperationException.class);
    }

    // ===================== pomocnicze =====================

    private static ProductOptionValue optionValue(String name, String grossDelta, boolean isDefault) {
        return new ProductOptionValue(null, name, PriceDelta.fromGross(new BigDecimal(grossDelta), VAT_23), isDefault);
    }

    private static ProductPrice grossPrice(String gross, VatRate vatRate) {
        return ProductPrice.fromGross(new Price(new BigDecimal(gross)), vatRate);
    }

    private static ProductVariant variant(String sku, String gross, VatRate vatRate, ProductOptionValue... values) {
        return new ProductVariant(null, new Sku(sku), grossPrice(gross, vatRate), new Stock(10), List.of(values));
    }
}

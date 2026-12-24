"use client";

import { tableSetupLabel } from "@/constants/booking";
import { PrintIcon } from "@/components/icons";
import { Button } from "@/components/ui/Button";
import { siteConfig } from "@/config/site";
import { BUSINESS_RULES } from "@/constants/settings";
import { CONFIRMATION_METHOD } from "@/constants/statuses";
import {
  formatInstant,
  formatInstantDate,
  formatInstantTime,
} from "@/lib/backend/rules";
import {
  formatMoney,
  formatPercent,
  formatWeekdayDate,
  parseDayMonthYear,
} from "@/lib/format";
import { formatLunarLong, solarToLunar } from "@/lib/lunar";
import { moneyInWords } from "@/lib/moneyWords";
import { refundPolicyRows, refundRateLabel } from "@/lib/refundPolicy";

import type { ContractView } from "../../lib/contractView";

import { ContractChanges } from "./ContractChanges";

const BLANK = "……………………………………";

const fill = (value: string) => value || BLANK;

const percent = (rate: number) => formatPercent(rate, 0);

/**
 * Printable service contract laid out the way Vietnamese contracts are
 * expected to read: national motto, legal bases, the two parties, numbered
 * articles, then both signatures. The browser's "Save as PDF" is the export.
 * The body is the content recorded at issuance; later changes are appended.
 */
export function ContractDocument({ view }: { view: ContractView }) {
  const { contract, confirmation, terms: settings } = view;
  const meals = [...(contract.issuedMeals ?? [])].sort((a, b) =>
    a.startsAt.localeCompare(b.startsAt)
  );
  const total = contract.issuedTotal;
  const [day, month, year] = formatInstantDate(contract.issuedAt).split("/");
  const legal = siteConfig.legal;
  const depositOf = (value: number) =>
    Math.ceil(Number((value * settings.minimumDepositRate).toFixed(2)));
  const deposit = depositOf(total);
  const compensations = new Map(
    meals.flatMap((meal) =>
      meal.compensations.map((item) => [item.equipmentName, item.unitPrice])
    )
  );

  return (
    <div className="contract-doc-shell">
      <div className="contract-doc-toolbar" data-print="hide">
        <span>
          Bản hợp đồng {contract.number}. Chọn “Lưu dưới dạng PDF” trong hộp
          thoại in để gửi khách qua Zalo hoặc email.
        </span>
        <Button variant="primary" onClick={() => window.print()}>
          <PrintIcon size={18} />
          In hoặc lưu PDF
        </Button>
      </div>

      <article className="contract-doc">
        <header className="contract-doc-motto">
          <b>CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM</b>
          <b className="contract-doc-motto-sub">Độc lập – Tự do – Hạnh phúc</b>
          <span className="contract-doc-rule" />
        </header>

        <h1 className="contract-doc-title">
          HỢP ĐỒNG CUNG CẤP DỊCH VỤ NẤU TIỆC LƯU ĐỘNG
        </h1>
        <p className="contract-doc-number">Số: {contract.number}</p>

        <ul className="contract-doc-bases">
          <li>Căn cứ Bộ luật Dân sự số 91/2015/QH13 ngày 24/11/2015;</li>
          <li>Căn cứ Luật Thương mại số 36/2005/QH11 ngày 14/6/2005;</li>
          <li>
            Căn cứ Luật Bảo vệ quyền lợi người tiêu dùng số 19/2023/QH15 ngày
            20/6/2023;
          </li>
          <li>Căn cứ Luật An toàn thực phẩm số 55/2010/QH12 ngày 17/6/2010;</li>
          <li>
            Căn cứ Luật Giao dịch điện tử số 20/2023/QH15 ngày 22/6/2023 đối với
            việc xác nhận hợp đồng trực tuyến;
          </li>
          <li>Căn cứ nhu cầu và khả năng của hai bên.</li>
        </ul>

        <p>
          Hôm nay, ngày {day} tháng {month} năm {year}, tại {legal.signingPlace}
          , chúng tôi gồm:
        </p>

        <section className="contract-doc-party">
          <h2>BÊN A (BÊN SỬ DỤNG DỊCH VỤ)</h2>
          <dl>
            <dt>Họ và tên</dt>
            <dd>{view.order?.customerName}</dd>
            <dt>Số CCCD</dt>
            <dd>{BLANK}</dd>
            <dt>Địa chỉ</dt>
            <dd>{fill(contract.customerAddress ?? "")}</dd>
            <dt>Điện thoại</dt>
            <dd>{view.order?.customerPhone}</dd>
          </dl>
        </section>

        <section className="contract-doc-party">
          <h2>BÊN B (BÊN CUNG CẤP DỊCH VỤ)</h2>
          <dl>
            <dt>Tên cơ sở</dt>
            <dd>{legal.name}</dd>
            <dt>Địa chỉ</dt>
            <dd>{fill(legal.address)}</dd>
            <dt>Mã số thuế</dt>
            <dd>{fill(legal.taxCode)}</dd>
            <dt>Đại diện</dt>
            <dd>
              {fill(legal.representative)} – Chức vụ:{" "}
              {legal.representativeTitle}
            </dd>
            <dt>Điện thoại</dt>
            <dd>{siteConfig.phone}</dd>
            <dt>Tài khoản</dt>
            <dd>{fill(legal.bankAccount)}</dd>
          </dl>
        </section>

        <p>
          Hai bên thống nhất ký kết hợp đồng cung cấp dịch vụ nấu tiệc lưu động
          với các điều khoản sau:
        </p>

        <section className="contract-doc-article">
          <h2>Điều 1. Nội dung dịch vụ</h2>
          <p>
            Bên B nấu và phục vụ tiệc tại địa điểm do Bên A cung cấp, gồm{" "}
            {meals.length} bữa tiệc như sau. Số bàn ăn là căn cứ tính tiền thực
            đơn, mỗi bàn tính cho {BUSINESS_RULES.guestsPerStandardTable} người;
            số bàn bố trí là số bàn đặt cùng lúc khi khách ngồi theo nhiều lượt.
          </p>
          {meals.map((meal, index) => {
            const current = view.meals.find((item) => item.id === meal.id);
            const survey = current?.survey;
            const date = parseDayMonthYear(formatInstantDate(meal.startsAt));
            return (
              <div key={meal.id} className="contract-doc-meal">
                <h3>
                  1.{index + 1}. Bữa {index + 1}:{" "}
                  {current?.name || meal.eventType}
                </h3>
                <table>
                  <tbody>
                    <tr>
                      <th>Ngày tổ chức</th>
                      <td>
                        {date
                          ? formatWeekdayDate(date)
                          : formatInstantDate(meal.startsAt)}
                        {date
                          ? ` (âm lịch: ${formatLunarLong(solarToLunar(date))})`
                          : null}
                      </td>
                    </tr>
                    <tr>
                      <th>Thời gian</th>
                      <td>
                        {formatInstantTime(meal.startsAt)}–
                        {formatInstantTime(meal.endsAt)} · {meal.eventType}
                      </td>
                    </tr>
                    <tr>
                      <th>Địa điểm</th>
                      <td>{meal.address}</td>
                    </tr>
                    <tr>
                      <th>Quy mô</th>
                      <td>
                        {meal.servingTables} bàn ăn;{" "}
                        {tableSetupLabel(meal.setupTables).toLowerCase()}
                      </td>
                    </tr>
                    <tr>
                      <th>Thực đơn</th>
                      <td>
                        {meal.dishes
                          .map(
                            (dish) =>
                              `${dish.name} (${formatMoney(dish.unitPrice)}/bàn)`
                          )
                          .join(", ")}
                      </td>
                    </tr>
                    <tr>
                      <th>Dịch vụ kèm theo</th>
                      <td>
                        {meal.services.length
                          ? meal.services
                              .map(
                                (service) =>
                                  `${service.name} × ${service.quantity} ${service.unit}`
                              )
                              .join(", ")
                          : "Không"}
                      </td>
                    </tr>
                    {survey ? (
                      <tr>
                        <th>Khảo sát địa điểm</th>
                        <td>
                          {[
                            `Cách cơ sở ${survey.distanceKm} km`,
                            ...survey.answers.map(
                              ({ question, answer }) => `${question}: ${answer}`
                            ),
                            survey.notes,
                          ]
                            .filter(Boolean)
                            .join("; ")}
                        </td>
                      </tr>
                    ) : null}
                  </tbody>
                </table>
              </div>
            );
          })}
        </section>

        <section className="contract-doc-article">
          <h2>Điều 2. Giá trị hợp đồng</h2>
          <table className="contract-doc-money">
            <thead>
              <tr>
                <th>Bữa</th>
                <th>Tiền món</th>
                <th>Dịch vụ</th>
                <th>Vận chuyển</th>
                <th>Phụ thu</th>
                <th>Thuế</th>
                <th>Thành tiền</th>
                <th>Cọc tối thiểu</th>
              </tr>
            </thead>
            <tbody>
              {meals.map((meal, index) => (
                <tr key={meal.id}>
                  <td>Bữa {index + 1}</td>
                  <td>{formatMoney(meal.price.dishAmount)}</td>
                  <td>{formatMoney(meal.price.serviceAmount)}</td>
                  <td>{formatMoney(meal.price.deliveryFee)}</td>
                  <td>{formatMoney(meal.price.surcharge)}</td>
                  <td>{formatMoney(Math.round(meal.price.taxAmount))}</td>
                  <td>{formatMoney(meal.price.total)}</td>
                  <td>{formatMoney(depositOf(meal.price.total))}</td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr>
                <td colSpan={6}>Tổng giá trị hợp đồng</td>
                <td>{formatMoney(total)}</td>
                <td>{formatMoney(deposit)}</td>
              </tr>
            </tfoot>
          </table>
          <p>
            <i>Bằng chữ: {moneyInWords(total)}.</i>
          </p>
          {meals.map((meal, index) =>
            meal.surchargeReason ? (
              <p key={meal.id}>
                Phụ thu bữa {index + 1}: {meal.surchargeReason}.
              </p>
            ) : null
          )}
          <p>
            Giá trên đã gồm thuế giá trị gia tăng {percent(settings.taxRate)} và
            được giữ cố định; Bên B không tự tăng giá khi giá nguyên liệu hoặc
            bảng giá thay đổi. Tổng mỗi bữa làm tròn tới bội số{" "}
            {formatMoney(settings.moneyRoundingUnit)} gần nhất.
          </p>
        </section>

        <section className="contract-doc-article">
          <h2>Điều 3. Đặt cọc và thanh toán</h2>
          <ol>
            <li>
              Trong {settings.temporaryHoldHours} giờ kể từ khi hợp đồng được
              phát hành (chậm nhất {formatInstant(contract.depositDeadline)}),
              Bên A đặt cọc từ {percent(settings.minimumDepositRate)} đến{" "}
              {percent(settings.maximumDepositRate)} giá trị hợp đồng, tối thiểu{" "}
              {formatMoney(deposit)} ({moneyInWords(deposit).toLowerCase()}),
              bằng tiền mặt, chuyển khoản hoặc thanh toán trực tuyến. Khoản cọc
              được xử lý theo Điều 328 Bộ luật Dân sự.
            </li>
            <li>
              Quá thời hạn trên mà chưa xác nhận hợp đồng và chưa đủ cọc thì Bên
              B không còn giữ chỗ.
            </li>
            <li>
              Số tiền còn lại thanh toán khi quyết toán từng bữa, sau khi đối
              chiếu dụng cụ và các khoản bồi thường (nếu có). Không áp dụng mua
              chịu.
            </li>
          </ol>
        </section>

        <section className="contract-doc-article">
          <h2>Điều 4. Điều chỉnh trước ngày tiệc</h2>
          <ol>
            <li>Không dời ngày tổ chức đã thỏa thuận.</li>
            <li>
              Đổi món đã chọn khi còn ít nhất {settings.dishChangeDeadlineDays}{" "}
              ngày trước giờ bắt đầu bữa; không thêm món mới.
            </li>
            <li>
              Tăng, giảm bàn ăn khi còn ít nhất{" "}
              {settings.tableChangeDeadlineDays} ngày; giảm tối đa{" "}
              {percent(settings.maximumTableReductionRate)} số bàn ký ban đầu.
              Tăng trên {BUSINESS_RULES.extraDepositTableThreshold} bàn trong
              một lần thì Bên A cọc bổ sung{" "}
              {percent(BUSINESS_RULES.extraDepositRate)} giá trị phần tăng.
            </li>
            <li>
              Mọi điều chỉnh lập thành phụ lục ghi rõ nội dung trước, sau và
              chênh lệch; phụ lục là bộ phận không tách rời của hợp đồng và chỉ
              có hiệu lực khi Bên A xác nhận và đã đủ cọc bổ sung (nếu có).
            </li>
          </ol>
        </section>

        <section className="contract-doc-article">
          <h2>Điều 5. Hủy bữa tiệc và hoàn tiền</h2>
          <p>
            Thời hạn tính từ lúc Bên B ghi nhận yêu cầu hủy đến giờ bắt đầu bữa.
            Tỷ lệ hoàn áp trên phần cọc bắt buộc của bữa; tiền trả trước vượt
            phần cọc này được hoàn đủ.
          </p>
          <table className="contract-doc-money">
            <thead>
              <tr>
                <th>Thời điểm hủy</th>
                <th>Hoàn phần cọc bắt buộc</th>
              </tr>
            </thead>
            <tbody>
              <tr>
                <td>Chưa đặt cọc</td>
                <td>Hủy miễn phí</td>
              </tr>
              {refundPolicyRows(settings.depositRefundTiers).map((row) => (
                <tr key={row.window}>
                  <td>{row.window}</td>
                  <td>{refundRateLabel(row.refundRate)}</td>
                </tr>
              ))}
              <tr>
                <td>Sau giờ bắt đầu hoặc vắng mặt</td>
                <td>{refundRateLabel(0)}</td>
              </tr>
            </tbody>
          </table>
        </section>

        <section className="contract-doc-article">
          <h2>Điều 6. Dụng cụ và bồi thường</h2>
          <p>
            Bên B mang dụng cụ phục vụ theo danh mục và đơn giá bồi thường đã
            thông báo. Sau tiệc hai bên đối chiếu số lượng; dụng cụ hư hỏng,
            thất lạc do Bên A chịu trách nhiệm được bồi thường theo đơn giá đã
            chốt. Hư hỏng do nhân viên Bên B gây ra không tính cho Bên A.
          </p>
          {compensations.size ? (
            <table className="contract-doc-money">
              <thead>
                <tr>
                  <th>Dụng cụ</th>
                  <th>Đơn giá bồi thường</th>
                </tr>
              </thead>
              <tbody>
                {[...compensations].map(([name, unitPrice]) => (
                  <tr key={name}>
                    <td>{name}</td>
                    <td>{formatMoney(unitPrice)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : null}
        </section>

        <section className="contract-doc-article">
          <h2>Điều 7. Quyền và nghĩa vụ của Bên A</h2>
          <ol>
            <li>
              Chuẩn bị mặt bằng, điện, nước theo kết quả khảo sát; cử người liên
              hệ tại địa điểm.
            </li>
            <li>Thanh toán đúng hạn theo Điều 3.</li>
            <li>
              Được cung cấp đúng thực đơn, số lượng, thời gian đã thỏa thuận và
              được thông tin đầy đủ về giá, điều kiện hủy theo pháp luật bảo vệ
              quyền lợi người tiêu dùng.
            </li>
          </ol>
        </section>

        <section className="contract-doc-article">
          <h2>Điều 8. Quyền và nghĩa vụ của Bên B</h2>
          <ol>
            <li>
              Bảo đảm an toàn thực phẩm theo Luật An toàn thực phẩm: nguyên liệu
              rõ nguồn gốc, chế biến và vận chuyển hợp vệ sinh.
            </li>
            <li>
              Phục vụ đúng thời gian, đủ nhân sự theo quy mô và số lượt đãi của
              từng bữa.
            </li>
            <li>Được thanh toán đầy đủ, đúng hạn theo hợp đồng.</li>
          </ol>
        </section>

        <section className="contract-doc-article">
          <h2>Điều 9. Sự kiện bất khả kháng</h2>
          <p>
            Bên không thực hiện được nghĩa vụ do sự kiện bất khả kháng theo Điều
            156 Bộ luật Dân sự (thiên tai, dịch bệnh, quyết định của cơ quan nhà
            nước…) phải báo ngay cho bên kia; hai bên thỏa thuận dời, giảm hoặc
            chấm dứt phần dịch vụ bị ảnh hưởng mà không phải bồi thường.
          </p>
        </section>

        <section className="contract-doc-article">
          <h2>Điều 10. Thỏa thuận khác</h2>
          {contract.termsText?.split("\n").map((line, index) => (
            <p key={index}>{line}</p>
          ))}
        </section>

        <section className="contract-doc-article">
          <h2>Điều 11. Giải quyết tranh chấp</h2>
          <p>
            Tranh chấp được giải quyết trước hết bằng thương lượng, hòa giải.
            Không thương lượng được thì một bên có quyền yêu cầu Tòa án nhân dân
            có thẩm quyền giải quyết theo quy định của pháp luật.
          </p>
        </section>

        <section className="contract-doc-article">
          <h2>Điều 12. Điều khoản chung</h2>
          <ol>
            <li>
              Hợp đồng có hiệu lực khi Bên A đã xác nhận (ký giấy hoặc xác nhận
              trực tuyến bằng tài khoản) và Bên B đã ghi nhận đủ cọc bắt buộc.
            </li>
            <li>
              Xác nhận trực tuyến có giá trị như bản ký giấy theo Luật Giao dịch
              điện tử.
            </li>
            <li>
              Hợp đồng lập thành 02 bản có giá trị pháp lý như nhau, mỗi bên giữ
              01 bản.
            </li>
          </ol>
        </section>

        <footer className="contract-doc-signatures">
          <div>
            <b>ĐẠI DIỆN BÊN A</b>
            <small>(Ký, ghi rõ họ tên)</small>
            {confirmation ? (
              <small className="contract-doc-online-confirmation">
                {confirmation.method === CONFIRMATION_METHOD.Paper
                  ? "Đã ký bản giấy"
                  : `Đã xác nhận trực tuyến bằng tài khoản ${
                      confirmation.accountPhone ?? confirmation.signerName
                    }`}{" "}
                lúc {formatInstant(confirmation.signedAt)}, phiên bản{" "}
                {confirmation.version}
              </small>
            ) : (
              <span className="contract-doc-sign-space" />
            )}
            <b>{confirmation?.signerName ?? view.order?.customerName}</b>
          </div>
          <div>
            <b>ĐẠI DIỆN BÊN B</b>
            <small>(Ký, ghi rõ họ tên, đóng dấu nếu có)</small>
            <span className="contract-doc-sign-space" />
            <b>{fill(legal.representative)}</b>
          </div>
        </footer>

        <ContractChanges view={view} />
      </article>
    </div>
  );
}
